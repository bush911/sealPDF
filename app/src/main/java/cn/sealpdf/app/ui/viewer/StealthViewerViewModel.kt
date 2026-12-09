package cn.sealpdf.app.ui.viewer

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.sealpdf.app.SealPdfApplication
import cn.sealpdf.app.core.crypto.StoredIdentityCert
import cn.sealpdf.app.core.pdf.PdfSecurityEngine
import cn.sealpdf.app.core.pdf.TempFileVault
import cn.sealpdf.app.core.pdf.UnlockForViewResult
import cn.sealpdf.app.core.pdf.UnlockedPdfSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed interface StealthViewerUiState {
    data object Closed : StealthViewerUiState

    data class Loading(val displayName: String) : StealthViewerUiState

    data class PasswordPrompt(
        val stagedFile: File,
        val displayName: String,
        val isExclusiveContainer: Boolean = false,
        val wrongPassword: Boolean = false,
        val isUnlocking: Boolean = false,
        val deleteSourceOnClose: Boolean = true
    ) : StealthViewerUiState

    data class CertificatePrompt(
        val stagedFile: File,
        val displayName: String,
        val errorMessage: String? = null,
        val isUnlocking: Boolean = false,
        val deleteSourceOnClose: Boolean = true
    ) : StealthViewerUiState

    data class Viewing(
        val stagedFile: File,
        val displayName: String,
        val pageCount: Int,
        val wasEncrypted: Boolean,
        val isExclusiveContainer: Boolean = false,
        val isCertificateEncrypted: Boolean = false,
        val unlockedByCertLabel: String? = null,
        val pdfVersion: Float,
        val deleteSourceOnClose: Boolean = true
    ) : StealthViewerUiState

    data class Error(
        val displayName: String,
        val message: String
    ) : StealthViewerUiState
}

/**
 * Zero-network, zero-trace offline PDF viewer ViewModel.
 *
 * Supports:
 * 1. Standard password-encrypted PDFs (AES-256 / AES-128)
 * 2. ISO 32000 PKCS#7 certificate-encrypted PDFs (with passwordless auto-matching against local `.p12` vault!)
 * 3. SealPDF Exclusive Containers (`.sealpdf`, Argon2id + AES-256-GCM)
 */
class StealthViewerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SealPdfApplication
    private val certVault = app.certificateVault
    private val renderMutex = Mutex()

    private var activeSession: UnlockedPdfSession? = null
    private var pdfRenderer: PdfRenderer? = null
    private var activeStagedFile: File? = null
    private var shouldDeleteStagedOnClose: Boolean = true

    private val bitmapCache = object : LruCache<Int, Bitmap>(24 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
    }

    private val _uiState = MutableStateFlow<StealthViewerUiState>(StealthViewerUiState.Closed)
    val uiState: StateFlow<StealthViewerUiState> = _uiState.asStateFlow()

    fun openFromUri(uri: Uri) {
        viewModelScope.launch {
            closeSessionInternal(deleteStaged = true)
            val guessedName = withContext(Dispatchers.IO) {
                TempFileVault.resolveDisplayName(app, uri)
            }
            _uiState.value = StealthViewerUiState.Loading(guessedName)

            val staged = withContext(Dispatchers.IO) {
                runCatching {
                    TempFileVault.stageUriToPrivateFile(
                        context = app,
                        uri = uri,
                        targetDir = TempFileVault.viewerDir(app),
                        prefix = "view"
                    )
                }
            }

            staged.onFailure { err ->
                _uiState.value = StealthViewerUiState.Error(
                    displayName = guessedName,
                    message = "无法读取该文档：${err.localizedMessage ?: "文件不可访问"}"
                )
            }.onSuccess { (file, name) ->
                activeStagedFile = file
                shouldDeleteStagedOnClose = true
                attemptUnlock(file, name, password = null, deleteSourceOnClose = true)
            }
        }
    }

    fun openExistingFileForVerification(file: File, displayName: String) {
        viewModelScope.launch {
            closeSessionInternal(deleteStaged = true)
            _uiState.value = StealthViewerUiState.Loading(displayName)
            activeStagedFile = file
            shouldDeleteStagedOnClose = false
            attemptUnlock(file, displayName, password = null, deleteSourceOnClose = false)
        }
    }

    fun submitPassword(password: String) {
        val prompt = _uiState.value as? StealthViewerUiState.PasswordPrompt ?: return
        if (prompt.isUnlocking) return

        viewModelScope.launch {
            _uiState.value = prompt.copy(isUnlocking = true, wrongPassword = false)
            attemptUnlock(
                file = prompt.stagedFile,
                displayName = prompt.displayName,
                password = password,
                deleteSourceOnClose = prompt.deleteSourceOnClose
            )
        }
    }

    fun unlockWithStoredIdentity(identity: StoredIdentityCert, manualPassword: String?) {
        val prompt = _uiState.value as? StealthViewerUiState.CertificatePrompt ?: return
        if (prompt.isUnlocking) return

        viewModelScope.launch {
            _uiState.value = prompt.copy(isUnlocking = true, errorMessage = null)
            val effectivePwd = manualPassword ?: certVault.getStoredPassphrase(identity.id)
            if (effectivePwd == null) {
                _uiState.value = prompt.copy(
                    isUnlocking = false,
                    errorMessage = "请输入「${identity.label}」的私钥保护密码"
                )
                return@launch
            }

            val result = withContext(Dispatchers.IO) {
                PdfSecurityEngine.unlockCertificatePdfForStealthViewing(
                    sourceFile = prompt.stagedFile,
                    p12File = certVault.getIdentityP12File(identity),
                    p12Password = effectivePwd,
                    alias = identity.alias,
                    certLabel = identity.label,
                    viewerTempDir = TempFileVault.viewerDir(app),
                    scratchDir = TempFileVault.scratchDir(app)
                )
            }

            handleUnlockResult(
                result = result,
                file = prompt.stagedFile,
                displayName = prompt.displayName,
                deleteSourceOnClose = prompt.deleteSourceOnClose,
                allowAutoCertMatch = false
            )
        }
    }

    fun retryAutoCertificateMatch() {
        val prompt = _uiState.value as? StealthViewerUiState.CertificatePrompt ?: return
        if (prompt.isUnlocking) return
        viewModelScope.launch {
            _uiState.value = prompt.copy(isUnlocking = true, errorMessage = null)
            val matched = tryAutoUnlockWithLocalIdentities(prompt.stagedFile)
            if (matched != null) {
                openSessionInRenderer(
                    session = matched,
                    file = prompt.stagedFile,
                    displayName = prompt.displayName,
                    deleteSourceOnClose = prompt.deleteSourceOnClose
                )
            } else {
                _uiState.value = prompt.copy(
                    isUnlocking = false,
                    errorMessage = "本机尚未匹配到可解开此文档的免密私钥证书，请手动选择或导入对应 .p12"
                )
            }
        }
    }

    private suspend fun attemptUnlock(
        file: File,
        displayName: String,
        password: String?,
        deleteSourceOnClose: Boolean
    ) {
        val result = withContext(Dispatchers.IO) {
            PdfSecurityEngine.unlockForStealthViewing(
                sourceFile = file,
                password = password,
                viewerTempDir = TempFileVault.viewerDir(app),
                scratchDir = TempFileVault.scratchDir(app)
            )
        }

        handleUnlockResult(
            result = result,
            file = file,
            displayName = displayName,
            deleteSourceOnClose = deleteSourceOnClose,
            allowAutoCertMatch = true
        )
    }

    private suspend fun handleUnlockResult(
        result: UnlockForViewResult,
        file: File,
        displayName: String,
        deleteSourceOnClose: Boolean,
        allowAutoCertMatch: Boolean
    ) {
        when (result) {
            is UnlockForViewResult.NeedsPassword -> {
                _uiState.value = StealthViewerUiState.PasswordPrompt(
                    stagedFile = file,
                    displayName = displayName,
                    isExclusiveContainer = result.isExclusiveContainer,
                    wrongPassword = result.wrongPassword,
                    isUnlocking = false,
                    deleteSourceOnClose = deleteSourceOnClose
                )
            }

            is UnlockForViewResult.NeedsCertificate -> {
                if (allowAutoCertMatch) {
                    val autoSession = tryAutoUnlockWithLocalIdentities(file)
                    if (autoSession != null) {
                        openSessionInRenderer(autoSession, file, displayName, deleteSourceOnClose)
                        return
                    }
                }
                _uiState.value = StealthViewerUiState.CertificatePrompt(
                    stagedFile = file,
                    displayName = displayName,
                    errorMessage = result.failedMessage,
                    isUnlocking = false,
                    deleteSourceOnClose = deleteSourceOnClose
                )
            }

            is UnlockForViewResult.Error -> {
                _uiState.value = StealthViewerUiState.Error(
                    displayName = displayName,
                    message = result.message
                )
            }

            is UnlockForViewResult.Unlocked -> {
                openSessionInRenderer(result.session, file, displayName, deleteSourceOnClose)
            }
        }
    }

    private suspend fun tryAutoUnlockWithLocalIdentities(file: File): UnlockedPdfSession? {
        return withContext(Dispatchers.IO) {
            val autoIdentities = certVault.identities.value.filter { it.autoUnlockEnabled }
            for (identity in autoIdentities) {
                val pwd = certVault.getStoredPassphrase(identity.id) ?: continue
                val res = PdfSecurityEngine.unlockCertificatePdfForStealthViewing(
                    sourceFile = file,
                    p12File = certVault.getIdentityP12File(identity),
                    p12Password = pwd,
                    alias = identity.alias,
                    certLabel = identity.label,
                    viewerTempDir = TempFileVault.viewerDir(app),
                    scratchDir = TempFileVault.scratchDir(app)
                )
                if (res is UnlockForViewResult.Unlocked) {
                    return@withContext res.session
                }
            }
            null
        }
    }

    private suspend fun openSessionInRenderer(
        session: UnlockedPdfSession,
        file: File,
        displayName: String,
        deleteSourceOnClose: Boolean
    ) {
        val initResult = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    val renderer = PdfRenderer(session.pfd)
                    activeSession = session
                    pdfRenderer = renderer
                    bitmapCache.evictAll()
                    renderer.pageCount
                }
            }
        }

        initResult.onSuccess { count ->
            _uiState.value = StealthViewerUiState.Viewing(
                stagedFile = file,
                displayName = displayName,
                pageCount = count,
                wasEncrypted = session.wasEncrypted,
                isExclusiveContainer = session.isExclusiveContainer,
                isCertificateEncrypted = session.isCertificateEncrypted,
                unlockedByCertLabel = session.unlockedByCertLabel,
                pdfVersion = session.pdfVersion,
                deleteSourceOnClose = deleteSourceOnClose
            )
        }.onFailure { err ->
            session.close()
            _uiState.value = StealthViewerUiState.Error(
                displayName = displayName,
                message = "系统渲染器初始化失败：${err.localizedMessage ?: "未知错误"}"
            )
        }
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? {
        bitmapCache.get(pageIndex)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            renderMutex.withLock {
                bitmapCache.get(pageIndex)?.let { cached ->
                    if (!cached.isRecycled) return@withLock cached
                }

                val renderer = pdfRenderer ?: return@withLock null
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null

                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val safeWidth = targetWidthPx.coerceIn(720, 2200)
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                        val safeHeight = (safeWidth * aspect).toInt().coerceIn(400, 3600)

                        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmapCache.put(pageIndex, bitmap)
                        bitmap
                    }
                }.getOrNull()
            }
        }
    }

    fun closeViewer() {
        viewModelScope.launch {
            closeSessionInternal(deleteStaged = true)
            _uiState.value = StealthViewerUiState.Closed
        }
    }

    private suspend fun closeSessionInternal(deleteStaged: Boolean) {
        withContext(Dispatchers.IO) {
            renderMutex.withLock {
                bitmapCache.evictAll()
                runCatching { pdfRenderer?.close() }
                pdfRenderer = null
                runCatching { activeSession?.close() }
                activeSession = null
            }
            if (deleteStaged && shouldDeleteStagedOnClose) {
                TempFileVault.secureDelete(activeStagedFile)
            }
            activeStagedFile = null
            shouldDeleteStagedOnClose = true
            TempFileVault.purgeDirectory(TempFileVault.scratchDir(app))
        }
    }

    override fun onCleared() {
        super.onCleared()
        bitmapCache.evictAll()
        runCatching { pdfRenderer?.close() }
        runCatching { activeSession?.close() }
        if (shouldDeleteStagedOnClose) {
            TempFileVault.secureDelete(activeStagedFile)
        }
        TempFileVault.purgeDirectory(TempFileVault.viewerDir(app))
    }
}
