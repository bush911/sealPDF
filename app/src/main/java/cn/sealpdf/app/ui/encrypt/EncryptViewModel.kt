package cn.sealpdf.app.ui.encrypt

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.sealpdf.app.SealPdfApplication
import cn.sealpdf.app.core.crypto.DocumentPermissions
import cn.sealpdf.app.core.crypto.EncryptRequest
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.PasswordGenerator
import cn.sealpdf.app.core.crypto.PasswordPreset
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.crypto.SelfVerifyCertificateKey
import cn.sealpdf.app.core.pdf.PdfInspectionResult
import cn.sealpdf.app.core.pdf.PdfSecurityEngine
import cn.sealpdf.app.core.pdf.TempFileVault
import cn.sealpdf.app.core.share.WeChatShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.cert.X509Certificate

class EncryptViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SealPdfApplication
    private val prefs = app.securityPreferences
    private val certVault = app.certificateVault

    private val _uiState = MutableStateFlow<EncryptUiState>(EncryptUiState.Home)
    val uiState: StateFlow<EncryptUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val guessedName = withContext(Dispatchers.IO) {
                TempFileVault.resolveDisplayName(app, uri)
            }
            _uiState.value = EncryptUiState.InspectingSource(guessedName)

            val stagedResult = withContext(Dispatchers.IO) {
                runCatching {
                    TempFileVault.stageUriToPrivateFile(
                        context = app,
                        uri = uri,
                        targetDir = TempFileVault.incomingDir(app),
                        prefix = "in"
                    )
                }
            }

            stagedResult.onFailure { err ->
                _uiState.value = EncryptUiState.Home
                _toastEvents.tryEmit("导入失败：${err.localizedMessage ?: "无法读取文件"}")
            }.onSuccess { (stagedFile, displayName) ->
                inspectStagedFile(stagedFile, displayName, sourcePassword = null)
            }
        }
    }

    fun importFromExistingFile(sourceFile: File, displayName: String) {
        viewModelScope.launch {
            _uiState.value = EncryptUiState.InspectingSource(displayName)
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val dest = File(TempFileVault.incomingDir(app), "in_${System.nanoTime()}.pdf")
                    sourceFile.copyTo(dest, overwrite = true)
                    dest
                }
            }
            copied.onFailure {
                _uiState.value = EncryptUiState.Home
                _toastEvents.tryEmit("载入待加密文件失败")
            }.onSuccess { staged ->
                inspectStagedFile(staged, displayName, sourcePassword = null)
            }
        }
    }

    fun submitSourcePassword(password: String) {
        val current = _uiState.value as? EncryptUiState.NeedsSourcePassword ?: return
        viewModelScope.launch {
            _uiState.value = EncryptUiState.InspectingSource(current.displayName)
            inspectStagedFile(current.stagedFile, current.displayName, sourcePassword = password)
        }
    }

    private suspend fun inspectStagedFile(
        stagedFile: File,
        displayName: String,
        sourcePassword: String?
    ) {
        val inspection = withContext(Dispatchers.IO) {
            PdfSecurityEngine.inspectPdf(
                sourceFile = stagedFile,
                displayName = displayName,
                sourcePassword = sourcePassword,
                scratchDir = TempFileVault.scratchDir(app)
            )
        }

        when (inspection) {
            is PdfInspectionResult.Ready -> {
                val defaults = prefs.settings.value
                val defaultSelfId = certVault.identities.value.firstOrNull()?.id
                _uiState.value = EncryptUiState.Configure(
                    stagedFile = stagedFile,
                    sourcePassword = sourcePassword,
                    report = inspection.report,
                    selectedSelfIdentityIds = if (defaultSelfId != null) setOf(defaultSelfId) else emptySet(),
                    algorithm = defaults.defaultAlgorithm,
                    stripMetadata = defaults.stripMetadataByDefault,
                    obfuscateFilename = defaults.obfuscateFilenameByDefault
                )
            }

            is PdfInspectionResult.NeedsSourcePassword -> {
                _uiState.value = EncryptUiState.NeedsSourcePassword(
                    stagedFile = stagedFile,
                    displayName = inspection.displayName,
                    fileSizeBytes = inspection.fileSizeBytes,
                    wrongPassword = inspection.wrongPasswordAttempted
                )
            }

            is PdfInspectionResult.Error -> {
                withContext(Dispatchers.IO) { TempFileVault.secureDelete(stagedFile) }
                _uiState.value = EncryptUiState.Home
                _toastEvents.tryEmit(inspection.message)
            }
        }
    }

    fun updateCredentialMode(mode: ProtectionCredentialMode) {
        updateConfigure {
            it.copy(
                credentialMode = mode,
                outputMode = if (mode == ProtectionCredentialMode.CERTIFICATE) {
                    OutputFormatMode.STANDARD_PDF
                } else {
                    it.outputMode
                },
                errorMessage = null
            )
        }
    }

    fun updatePassword(newPassword: String) {
        updateConfigure { it.copy(password = newPassword, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        updateConfigure { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun generatePassword(preset: PasswordPreset) {
        val generated = PasswordGenerator.generate(preset)
        updateConfigure {
            it.copy(
                password = generated,
                passwordVisible = true,
                errorMessage = null
            )
        }
    }

    fun toggleRecipientSelection(recipientId: String) {
        updateConfigure { cfg ->
            val next = cfg.selectedRecipientIds.toMutableSet()
            if (!next.add(recipientId)) next.remove(recipientId)
            cfg.copy(selectedRecipientIds = next, errorMessage = null)
        }
    }

    fun toggleSelfIdentitySelection(identityId: String) {
        updateConfigure { cfg ->
            val next = cfg.selectedSelfIdentityIds.toMutableSet()
            if (!next.add(identityId)) next.remove(identityId)
            cfg.copy(selectedSelfIdentityIds = next, errorMessage = null)
        }
    }

    fun updateOutputMode(mode: OutputFormatMode) {
        updateConfigure { it.copy(outputMode = mode, errorMessage = null) }
    }

    fun updateAlgorithm(algorithm: EncryptionAlgorithm) {
        updateConfigure { it.copy(algorithm = algorithm) }
    }

    fun updateStripMetadata(enabled: Boolean) {
        updateConfigure { it.copy(stripMetadata = enabled) }
    }

    fun updateObfuscateFilename(enabled: Boolean) {
        updateConfigure { it.copy(obfuscateFilename = enabled) }
    }

    fun updateCustomOutputName(name: String) {
        updateConfigure { it.copy(customOutputName = name) }
    }

    fun updatePermissions(transform: (DocumentPermissions) -> DocumentPermissions) {
        updateConfigure { it.copy(permissions = transform(it.permissions)) }
    }

    fun toggleAdvancedExpanded() {
        updateConfigure { it.copy(advancedExpanded = !it.advancedExpanded) }
    }

    fun startEncryption() {
        val config = _uiState.value as? EncryptUiState.Configure ?: return

        val certs = mutableListOf<X509Certificate>()
        val names = mutableListOf<String>()
        var selfVerifyKey: SelfVerifyCertificateKey? = null

        if (config.credentialMode == ProtectionCredentialMode.PASSWORD) {
            if (config.password.isBlank()) {
                updateConfigure { it.copy(errorMessage = "请先输入或生成一个打开口令") }
                return
            }
        } else {
            val selectedRecipients = certVault.recipients.value.filter { it.id in config.selectedRecipientIds }
            val selectedSelfIds = certVault.identities.value.filter { it.id in config.selectedSelfIdentityIds }

            selectedRecipients.forEach { rec ->
                certVault.loadRecipientX509(rec.id)?.let { x509 ->
                    certs += x509
                    names += rec.label
                }
            }
            selectedSelfIds.forEach { selfId ->
                certVault.loadIdentityPublicX509(selfId.id)?.let { x509 ->
                    certs += x509
                    names += "${selfId.label} (我)"
                    if (selfVerifyKey == null) {
                        val storedPwd = certVault.getStoredPassphrase(selfId.id)
                        if (storedPwd != null) {
                            selfVerifyKey = SelfVerifyCertificateKey(
                                p12File = certVault.getIdentityP12File(selfId),
                                p12Password = storedPwd,
                                alias = selfId.alias
                            )
                        }
                    }
                }
            }

            if (certs.isEmpty()) {
                updateConfigure { it.copy(errorMessage = "请至少选择一张好友公钥或个人证书") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.value = EncryptUiState.Encrypting(
                displayName = config.report.displayName,
                progress = 0.08f,
                stageMessage = "正在初始化本地加密沙箱…"
            )

            val request = EncryptRequest(
                credentialMode = config.credentialMode,
                userPassword = config.password,
                recipientCertificates = certs,
                recipientDisplayNames = names,
                selfVerifyKey = selfVerifyKey,
                outputMode = if (config.credentialMode == ProtectionCredentialMode.CERTIFICATE) {
                    OutputFormatMode.STANDARD_PDF
                } else {
                    config.outputMode
                },
                algorithm = config.algorithm,
                stripMetadata = config.stripMetadata,
                permissions = config.permissions,
                obfuscateFilename = config.obfuscateFilename,
                customOutputName = config.customOutputName.takeIf { it.isNotBlank() }
            )

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    TempFileVault.purgeDirectory(TempFileVault.outgoingDir(app))

                    val outcome = PdfSecurityEngine.encryptAndSanitize(
                        sourceFile = config.stagedFile,
                        originalDisplayName = config.report.displayName,
                        sourcePassword = config.sourcePassword,
                        outputDir = TempFileVault.outgoingDir(app),
                        scratchDir = TempFileVault.scratchDir(app),
                        request = request,
                        onProgress = { progress, message ->
                            _uiState.value = EncryptUiState.Encrypting(
                                displayName = config.report.displayName,
                                progress = progress,
                                stageMessage = message
                            )
                        }
                    )
                    TempFileVault.secureDelete(config.stagedFile)
                    TempFileVault.purgeDirectory(TempFileVault.scratchDir(app))
                    outcome
                }
            }

            result.onSuccess { outcome ->
                _uiState.value = EncryptUiState.Result(
                    outcome = outcome,
                    passwordUsed = if (config.credentialMode == ProtectionCredentialMode.PASSWORD) {
                        config.password
                    } else {
                        null
                    },
                    passwordVisible = false
                )
            }.onFailure { err ->
                _uiState.value = config.copy(
                    errorMessage = "加密失败：${err.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    fun toggleResultPasswordVisibility() {
        val current = _uiState.value as? EncryptUiState.Result ?: return
        _uiState.value = current.copy(passwordVisible = !current.passwordVisible)
    }

    fun markSharedOnce() {
        val current = _uiState.value as? EncryptUiState.Result ?: return
        _uiState.value = current.copy(hasSharedOnce = true)
    }

    fun exportResultToUri(destinationUri: Uri) {
        val current = _uiState.value as? EncryptUiState.Result ?: return
        viewModelScope.launch {
            val copyResult = withContext(Dispatchers.IO) {
                WeChatShareHelper.copyFileToUri(app, current.outcome.outputFile, destinationUri)
            }
            copyResult.onSuccess {
                _uiState.value = current.copy(savedToDeviceMessage = "已安全保存到所选本地目录")
                _toastEvents.tryEmit("已保存到手机本地目录")
            }.onFailure { err ->
                _toastEvents.tryEmit("保存失败：${err.localizedMessage ?: "无写入权限"}")
            }
        }
    }

    /**
     * Returns cleanly to Home from Configure/Result without getting stuck.
     * Note: From Result, keeps outgoing file alive briefly if user didn't explicitly burn it,
     * or shreds when [shredOutgoing] is true.
     */
    fun returnToHome(shredOutgoing: Boolean = false) {
        val current = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            when (current) {
                is EncryptUiState.NeedsSourcePassword -> TempFileVault.secureDelete(current.stagedFile)
                is EncryptUiState.Configure -> TempFileVault.secureDelete(current.stagedFile)
                is EncryptUiState.Result -> if (shredOutgoing) TempFileVault.secureDelete(current.outcome.outputFile)
                else -> Unit
            }
            TempFileVault.purgeDirectory(TempFileVault.incomingDir(app))
            TempFileVault.purgeDirectory(TempFileVault.scratchDir(app))
            if (shredOutgoing) {
                TempFileVault.purgeDirectory(TempFileVault.outgoingDir(app))
            }
        }
        _uiState.value = EncryptUiState.Home
    }

    fun cancelToHomeAndShred() = returnToHome(shredOutgoing = true)

    fun burnTempFilesAndReturnHome() {
        viewModelScope.launch(Dispatchers.IO) {
            TempFileVault.purgeAllTempFiles(app)
        }
        _uiState.value = EncryptUiState.Home
        _toastEvents.tryEmit("临时加密副本与缓存已安全销毁")
    }

    private fun updateConfigure(transform: (EncryptUiState.Configure) -> EncryptUiState.Configure) {
        val current = _uiState.value as? EncryptUiState.Configure ?: return
        _uiState.value = transform(current)
    }

    override fun onCleared() {
        super.onCleared()
        TempFileVault.purgeNonOutgoing(app)
    }
}
