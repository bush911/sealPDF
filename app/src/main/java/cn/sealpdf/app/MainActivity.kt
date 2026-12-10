package cn.sealpdf.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.sealpdf.app.core.crypto.CertificateVault
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.StoredIdentityCert
import cn.sealpdf.app.core.crypto.StoredRecipientCert
import cn.sealpdf.app.core.pdf.TempFileVault
import cn.sealpdf.app.core.share.WeChatShareHelper
import cn.sealpdf.app.data.SecuritySettings
import cn.sealpdf.app.ui.certs.CertificateManagerScreen
import cn.sealpdf.app.ui.components.ExpressiveProcessingCard
import cn.sealpdf.app.ui.encrypt.ConfigureEncryptScreen
import cn.sealpdf.app.ui.encrypt.EncryptResultScreen
import cn.sealpdf.app.ui.encrypt.EncryptUiState
import cn.sealpdf.app.ui.encrypt.EncryptViewModel
import cn.sealpdf.app.ui.encrypt.HomeScreen
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.settings.AboutScreen
import cn.sealpdf.app.ui.settings.SettingsScreen
import cn.sealpdf.app.ui.theme.SealPdfTheme
import cn.sealpdf.app.ui.viewer.StealthViewerScreen
import cn.sealpdf.app.ui.viewer.StealthViewerUiState
import cn.sealpdf.app.ui.viewer.StealthViewerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

private enum class SubOverlayPage {
    NONE,
    SETTINGS,
    ABOUT,
    CERTIFICATES
}

class MainActivity : ComponentActivity() {

    private val encryptViewModel: EncryptViewModel by viewModels()
    private val viewerViewModel: StealthViewerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        val app = application as SealPdfApplication
        val prefs = app.securityPreferences
        val certVault = app.certificateVault

        setContent {
            val settings by prefs.settings.collectAsStateWithLifecycle()
            val identities by certVault.identities.collectAsStateWithLifecycle()
            val recipients by certVault.recipients.collectAsStateWithLifecycle()
            val encryptState by encryptViewModel.uiState.collectAsStateWithLifecycle()
            val viewerState by viewerViewModel.uiState.collectAsStateWithLifecycle()

            val shouldProtectScreen = settings.flagSecureEnabled ||
                viewerState !is StealthViewerUiState.Closed
            LaunchedEffect(shouldProtectScreen) {
                if (shouldProtectScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            SealPdfTheme(
                themeMode = settings.themeMode,
                themeColor = settings.themeColor,
                language = settings.language
            ) {
                SealPdfRoot(
                    encryptState = encryptState,
                    viewerState = viewerState,
                    settings = settings,
                    certVault = certVault,
                    identities = identities,
                    recipients = recipients,
                    encryptViewModel = encryptViewModel,
                    viewerViewModel = viewerViewModel,
                    onUpdateSettings = { prefs.update(it) },
                    onShareToWeChat = { file, name, mimeType ->
                        val ok = WeChatShareHelper.shareToWeChatOrChooser(
                            context = this@MainActivity,
                            encryptedFile = file,
                            displayName = name,
                            mimeType = mimeType,
                            preferDirectWeChat = true
                        )
                        if (ok) encryptViewModel.markSharedOnce()
                        ok
                    },
                    onShareViaSystem = { file, name, mimeType ->
                        val ok = WeChatShareHelper.shareViaSystemChooser(
                            context = this@MainActivity,
                            encryptedFile = file,
                            displayName = name,
                            mimeType = mimeType
                        )
                        if (ok) encryptViewModel.markSharedOnce()
                        ok
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    viewerViewModel.closeViewer()
                    encryptViewModel.importFromUri(uri)
                }
            }

            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri != null) {
                    viewerViewModel.openFromUri(uri)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SealPdfRoot(
    encryptState: EncryptUiState,
    viewerState: StealthViewerUiState,
    settings: SecuritySettings,
    certVault: CertificateVault,
    identities: List<StoredIdentityCert>,
    recipients: List<StoredRecipientCert>,
    encryptViewModel: EncryptViewModel,
    viewerViewModel: StealthViewerViewModel,
    onUpdateSettings: ((SecuritySettings) -> SecuritySettings) -> Unit,
    onShareToWeChat: (File, String, String) -> Boolean,
    onShareViaSystem: (File, String, String) -> Boolean
) {
    val context = LocalContext.current
    val s = LocalSealStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var subPage by remember { mutableStateOf(SubOverlayPage.NONE) }
    var certReturnPage by remember { mutableStateOf(SubOverlayPage.NONE) }

    val openForEncryptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            subPage = SubOverlayPage.NONE
            encryptViewModel.importFromUri(uri)
        }
    }

    val openForStealthViewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            subPage = SubOverlayPage.NONE
            viewerViewModel.openFromUri(uri)
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) encryptViewModel.exportResultToUri(uri)
    }

    val saveSealContainerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) encryptViewModel.exportResultToUri(uri)
    }

    LaunchedEffect(Unit) {
        encryptViewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Complete layered back navigation (fixes returning from ResultScreen cleanly to Home!)
    BackHandler(enabled = subPage != SubOverlayPage.NONE) {
        subPage = when (subPage) {
            SubOverlayPage.ABOUT -> SubOverlayPage.SETTINGS
            SubOverlayPage.CERTIFICATES -> certReturnPage
            SubOverlayPage.SETTINGS -> SubOverlayPage.NONE
            SubOverlayPage.NONE -> SubOverlayPage.NONE
        }
    }
    BackHandler(enabled = subPage == SubOverlayPage.NONE && viewerState !is StealthViewerUiState.Closed) {
        viewerViewModel.closeViewer()
    }
    BackHandler(
        enabled = subPage == SubOverlayPage.NONE &&
            viewerState is StealthViewerUiState.Closed &&
            encryptState !is EncryptUiState.Home &&
            encryptState !is EncryptUiState.Encrypting
    ) {
        when (encryptState) {
            is EncryptUiState.Result -> encryptViewModel.returnToHome(shredOutgoing = false)
            else -> encryptViewModel.cancelToHomeAndShred()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Base Layer: Primary Encryption Flow
            when (encryptState) {
                EncryptUiState.Home -> {
                    HomeScreen(
                        identityCount = identities.size,
                        recipientCount = recipients.size,
                        onPickPdfToEncrypt = {
                            openForEncryptLauncher.launch(arrayOf("application/pdf"))
                        },
                        onPickPdfToViewOffline = {
                            openForStealthViewLauncher.launch(
                                arrayOf("application/pdf", "application/octet-stream", "*/*")
                            )
                        },
                        onOpenCertificates = {
                            certReturnPage = SubOverlayPage.NONE
                            subPage = SubOverlayPage.CERTIFICATES
                        },
                        onOpenSettings = { subPage = SubOverlayPage.SETTINGS }
                    )
                }

                is EncryptUiState.InspectingSource -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LoadingIndicator(modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = s.inspectingTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = encryptState.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is EncryptUiState.NeedsSourcePassword -> {
                    HomeScreen(
                        identityCount = identities.size,
                        recipientCount = recipients.size,
                        onPickPdfToEncrypt = { openForEncryptLauncher.launch(arrayOf("application/pdf")) },
                        onPickPdfToViewOffline = {
                            openForStealthViewLauncher.launch(
                                arrayOf("application/pdf", "application/octet-stream", "*/*")
                            )
                        },
                        onOpenCertificates = {
                            certReturnPage = SubOverlayPage.NONE
                            subPage = SubOverlayPage.CERTIFICATES
                        },
                        onOpenSettings = { subPage = SubOverlayPage.SETTINGS }
                    )
                    SourcePasswordDialog(
                        displayName = encryptState.displayName,
                        wrongPassword = encryptState.wrongPassword,
                        onSubmit = { encryptViewModel.submitSourcePassword(it) },
                        onDismiss = { encryptViewModel.cancelToHomeAndShred() }
                    )
                }

                is EncryptUiState.Configure -> {
                    ConfigureEncryptScreen(
                        state = encryptState,
                        identities = identities,
                        recipients = recipients,
                        onBack = { encryptViewModel.cancelToHomeAndShred() },
                        onCredentialModeChange = { encryptViewModel.updateCredentialMode(it) },
                        onPasswordChange = { encryptViewModel.updatePassword(it) },
                        onTogglePasswordVisibility = { encryptViewModel.togglePasswordVisibility() },
                        onGeneratePassword = { encryptViewModel.generatePassword(it) },
                        onToggleRecipient = { encryptViewModel.toggleRecipientSelection(it) },
                        onToggleSelfIdentity = { encryptViewModel.toggleSelfIdentitySelection(it) },
                        onOpenCertificateManager = {
                            certReturnPage = SubOverlayPage.NONE
                            subPage = SubOverlayPage.CERTIFICATES
                        },
                        onOutputModeChange = { encryptViewModel.updateOutputMode(it) },
                        onAlgorithmChange = { encryptViewModel.updateAlgorithm(it) },
                        onStripMetadataChange = { encryptViewModel.updateStripMetadata(it) },
                        onObfuscateFilenameChange = { encryptViewModel.updateObfuscateFilename(it) },
                        onCustomOutputNameChange = { encryptViewModel.updateCustomOutputName(it) },
                        onPermissionsChange = { encryptViewModel.updatePermissions(it) },
                        onToggleAdvanced = { encryptViewModel.toggleAdvancedExpanded() },
                        onStartEncrypt = { encryptViewModel.startEncryption() },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                is EncryptUiState.Encrypting -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveProcessingCard(
                            progress = encryptState.progress,
                            stageMessage = encryptState.stageMessage
                        )
                    }
                }

                is EncryptUiState.Result -> {
                    EncryptResultScreen(
                        state = encryptState,
                        onReturnHome = { encryptViewModel.returnToHome(shredOutgoing = false) },
                        onNewEncrypt = {
                            encryptViewModel.returnToHome(shredOutgoing = false)
                            openForEncryptLauncher.launch(arrayOf("application/pdf"))
                        },
                        onTogglePasswordVisibility = { encryptViewModel.toggleResultPasswordVisibility() },
                        onShareToWeChat = {
                            val ok = onShareToWeChat(
                                encryptState.outcome.outputFile,
                                encryptState.outcome.outputDisplayName,
                                encryptState.outcome.outputMode.mimeType
                            )
                            if (!ok) {
                                scope.launch { snackbarHostState.showSnackbar(s.toastNoShareTarget) }
                            }
                        },
                        onShareViaSystem = {
                            val ok = onShareViaSystem(
                                encryptState.outcome.outputFile,
                                encryptState.outcome.outputDisplayName,
                                encryptState.outcome.outputMode.mimeType
                            )
                            if (!ok) {
                                scope.launch { snackbarHostState.showSnackbar(s.toastNoChooser) }
                            }
                        },
                        onSaveLocally = {
                            if (encryptState.outcome.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE) {
                                saveSealContainerLauncher.launch(encryptState.outcome.outputDisplayName)
                            } else {
                                savePdfLauncher.launch(encryptState.outcome.outputDisplayName)
                            }
                        },
                        onVerifyInStealthViewer = { file, name ->
                            viewerViewModel.openExistingFileForVerification(file, name)
                        },
                        onBurnAndReturnHome = { encryptViewModel.burnTempFilesAndReturnHome() },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }
            }

            // Stealth Zero-Network Offline Viewer Layer
            if (viewerState !is StealthViewerUiState.Closed) {
                StealthViewerScreen(
                    state = viewerState,
                    identities = identities,
                    onSubmitPassword = { viewerViewModel.submitPassword(it) },
                    onUnlockWithIdentity = { identity, pwd ->
                        viewerViewModel.unlockWithStoredIdentity(identity, pwd)
                    },
                    onRetryAutoCertMatch = { viewerViewModel.retryAutoCertificateMatch() },
                    onOpenCertificateManager = {
                        certReturnPage = SubOverlayPage.NONE
                        subPage = SubOverlayPage.CERTIFICATES
                    },
                    onRenderPage = { pageIdx, widthPx ->
                        viewerViewModel.renderPage(pageIdx, widthPx)
                    },
                    onEncryptPlaintextPdf = { stagedFile, displayName ->
                        encryptViewModel.importFromExistingFile(stagedFile, displayName)
                        viewerViewModel.closeViewer()
                    },
                    onClose = { viewerViewModel.closeViewer() }
                )
            }

            // Full-Screen Settings / About / Certificate Manager Layer (BioUnlock style)
            when (subPage) {
                SubOverlayPage.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        identityCount = identities.size,
                        recipientCount = recipients.size,
                        onUpdateSettings = onUpdateSettings,
                        onOpenCertificates = {
                            certReturnPage = SubOverlayPage.SETTINGS
                            subPage = SubOverlayPage.CERTIFICATES
                        },
                        onPurgeAllCacheNow = {
                            scope.launch(Dispatchers.IO) {
                                TempFileVault.purgeAllTempFiles(context)
                            }
                            scope.launch { snackbarHostState.showSnackbar(s.toastPurgedCache) }
                        },
                        onOpenAbout = { subPage = SubOverlayPage.ABOUT },
                        onBack = { subPage = SubOverlayPage.NONE }
                    )
                }

                SubOverlayPage.ABOUT -> {
                    AboutScreen(onBack = { subPage = SubOverlayPage.SETTINGS })
                }

                SubOverlayPage.CERTIFICATES -> {
                    CertificateManagerScreen(
                        vault = certVault,
                        identities = identities,
                        recipients = recipients,
                        onBack = { subPage = certReturnPage },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                SubOverlayPage.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SourcePasswordDialog(
    displayName: String,
    wrongPassword: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalSealStrings.current
    var pwd by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(s.sourceEncryptedTitle) },
        text = {
            Column {
                Text(
                    text = s.sourceEncryptedBody(displayName),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(s.sourcePasswordLabel) },
                    isError = wrongPassword,
                    supportingText = if (wrongPassword) {
                        { Text(s.sourcePasswordWrong) }
                    } else null,
                    visualTransformation = if (visible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (pwd.isNotEmpty()) onSubmit(pwd) }
                    ),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pwd) },
                enabled = pwd.isNotEmpty(),
                shape = CircleShape
            ) { Text(s.unlockContinueBtn) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
