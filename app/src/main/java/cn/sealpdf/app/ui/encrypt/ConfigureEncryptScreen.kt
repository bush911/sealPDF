package cn.sealpdf.app.ui.encrypt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cn.sealpdf.app.core.crypto.DocumentPermissions
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.PasswordGenerator
import cn.sealpdf.app.core.crypto.PasswordPreset
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.crypto.StoredIdentityCert
import cn.sealpdf.app.core.crypto.StoredRecipientCert
import cn.sealpdf.app.core.share.FilenameSanitizer
import cn.sealpdf.app.core.share.WeChatShareHelper
import cn.sealpdf.app.ui.components.CapsuleTileSelector
import cn.sealpdf.app.ui.components.ExpressiveDivider
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveTopBar
import cn.sealpdf.app.ui.components.MetadataReportSheet
import cn.sealpdf.app.ui.components.PasswordStrengthBar
import cn.sealpdf.app.ui.components.formatFileSize
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.theme.LocalSealPalette
import cn.sealpdf.app.ui.theme.MonoCodeStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConfigureEncryptScreen(
    state: EncryptUiState.Configure,
    identities: List<StoredIdentityCert>,
    recipients: List<StoredRecipientCert>,
    onBack: () -> Unit,
    onCredentialModeChange: (ProtectionCredentialMode) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onGeneratePassword: (PasswordPreset) -> Unit,
    onToggleRecipient: (String) -> Unit,
    onToggleSelfIdentity: (String) -> Unit,
    onOpenCertificateManager: () -> Unit,
    onOutputModeChange: (OutputFormatMode) -> Unit,
    onAlgorithmChange: (EncryptionAlgorithm) -> Unit,
    onStripMetadataChange: (Boolean) -> Unit,
    onObfuscateFilenameChange: (Boolean) -> Unit,
    onCustomOutputNameChange: (String) -> Unit,
    onPermissionsChange: ((DocumentPermissions) -> DocumentPermissions) -> Unit,
    onToggleAdvanced: () -> Unit,
    onStartEncrypt: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    val s = LocalSealStrings.current
    val scrollState = rememberScrollState()
    var showMetadataSheet by remember { mutableStateOf(false) }

    val strengthReport = remember(state.password) {
        PasswordGenerator.evaluateStrength(state.password)
    }

    val effectiveExtension = if (state.credentialMode == ProtectionCredentialMode.CERTIFICATE) {
        OutputFormatMode.STANDARD_PDF.fileExtension
    } else {
        state.outputMode.fileExtension
    }

    val previewOutputFilename = remember(
        state.report.displayName,
        state.obfuscateFilename,
        state.customOutputName,
        effectiveExtension
    ) {
        FilenameSanitizer.buildOutputFilename(
            originalName = state.report.displayName,
            obfuscate = state.obfuscateFilename,
            customName = state.customOutputName.takeIf { it.isNotBlank() },
            extension = effectiveExtension
        )
    }

    val totalSelectedCerts = state.selectedRecipientIds.size + state.selectedSelfIdentityIds.size
    val canProceed = when (state.credentialMode) {
        ProtectionCredentialMode.PASSWORD -> state.password.isNotBlank()
        ProtectionCredentialMode.CERTIFICATE -> totalSelectedCerts > 0
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = cs.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                ExpressiveTopBar(
                    title = s.configureTitle,
                    subtitle = s.configureSubtitle,
                    onBack = onBack
                )
            }
        },
        bottomBar = {
            Surface(
                color = cs.surface,
                border = BorderStroke(0.6.dp, cs.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onStartEncrypt,
                        enabled = canProceed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = when {
                                state.credentialMode == ProtectionCredentialMode.CERTIFICATE -> Icons.Rounded.Badge
                                state.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE -> Icons.Rounded.EnhancedEncryption
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when {
                                state.credentialMode == ProtectionCredentialMode.CERTIFICATE ->
                                    s.btnEncryptWithCerts(totalSelectedCerts)
                                state.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE && state.stripMetadata ->
                                    s.btnSealExclusiveAndStrip
                                state.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE ->
                                    s.btnSealExclusive
                                state.stripMetadata ->
                                    s.btnEncryptAndStrip
                                else ->
                                    s.btnEncryptOnly
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: File Summary & Metadata Sanitizer
            ExpressiveGroupCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.report.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.fileMetaLine(
                                pages = state.report.pageCount,
                                sizeStr = formatFileSize(state.report.fileSizeBytes),
                                version = state.report.pdfVersion,
                                wasEncrypted = state.report.wasAlreadyEncrypted
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                ExpressiveDivider()

                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = s.metadataStripTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (state.report.hasSensitiveMetadata) {
                                        s.detectedMetadataSub(state.report.metadataEntries.size)
                                    } else {
                                        s.metadataStripCleanSub
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.report.hasSensitiveMetadata) {
                                        palette.warningFg
                                    } else {
                                        cs.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        Switch(
                            checked = state.stripMetadata,
                            onCheckedChange = onStripMetadataChange,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AssistChip(
                        onClick = { showMetadataSheet = true },
                        label = {
                            Text(
                                text = if (state.report.hasSensitiveMetadata) {
                                    s.detectedMetadataBtn(state.report.metadataEntries.size)
                                } else {
                                    s.metadataInspectBtnClean
                                }
                            )
                        },
                        shape = CircleShape
                    )
                }
            }

            // Section 2: Credential Mode Switch (Password vs X.509 Certificate)
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(ProtectionCredentialMode.PASSWORD, Icons.Rounded.Key, s.tabPassword),
                            Triple(ProtectionCredentialMode.CERTIFICATE, Icons.Rounded.Badge, s.tabCertificate)
                        ),
                        selected = state.credentialMode,
                        onSelected = onCredentialModeChange
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.credentialMode == ProtectionCredentialMode.PASSWORD) {
                        Text(
                            text = s.setPasswordTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.setPasswordSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.password,
                            onValueChange = onPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = if (state.passwordVisible) MonoCodeStyle else MaterialTheme.typography.bodyLarge,
                            label = { Text(s.passwordFieldLabel) },
                            placeholder = { Text(s.passwordFieldPlaceholder) },
                            isError = state.errorMessage != null,
                            supportingText = state.errorMessage?.let { err -> { Text(err) } },
                            visualTransformation = if (state.passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Password
                            ),
                            trailingIcon = {
                                Row {
                                    if (state.password.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                WeChatShareHelper.copySensitivePassword(context, state.password)
                                                onShowMessage(s.passwordCopiedToast)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = s.copyPasswordBtn,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = onTogglePasswordVisibility) {
                                        Icon(
                                            imageVector = if (state.passwordVisible) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        PasswordStrengthBar(report = strengthReport)

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = s.randomPasswordTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PasswordPreset.entries.forEach { preset ->
                                AssistChip(
                                    onClick = { onGeneratePassword(preset) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(s.presetLabel(preset)) },
                                    shape = CircleShape
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.warningBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = s.certModeBannerTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.warningFg,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = s.certModeBannerBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.warningFg
                                )
                            }
                        }

                        if (state.errorMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.selectRecipientsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = onOpenCertificateManager,
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.manageImportBtn, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (recipients.isEmpty() && identities.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.emptyCertsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            if (recipients.isNotEmpty()) {
                                Text(
                                    text = s.recipientBookLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                recipients.forEach { rec ->
                                    val checked = rec.id in state.selectedRecipientIds
                                    CertSelectableRow(
                                        title = rec.label,
                                        subtitle = "${s.publicKeyFingerprintPrefix}${rec.sha256Fingerprint.take(17)}…",
                                        checked = checked,
                                        onToggle = { onToggleRecipient(rec.id) }
                                    )
                                }
                            }

                            if (identities.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = s.myCertsLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                identities.forEach { selfId ->
                                    val checked = selfId.id in state.selectedSelfIdentityIds
                                    CertSelectableRow(
                                        title = "${selfId.label}${s.selfCertSuffix}",
                                        subtitle = if (selfId.autoUnlockEnabled) {
                                            "${s.selfCertAutoUnlockPrefix}${selfId.sha256Fingerprint.take(14)}…"
                                        } else {
                                            "${s.privateKeyFingerprintPrefix}${selfId.sha256Fingerprint.take(17)}…"
                                        },
                                        checked = checked,
                                        onToggle = { onToggleSelfIdentity(selfId.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Output Mode & Algorithm
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (state.credentialMode == ProtectionCredentialMode.PASSWORD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.outputModeSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (state.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE) {
                                    palette.warningBg
                                } else {
                                    palette.successBg
                                }
                            ) {
                                Text(
                                    text = s.outputModeBadge(state.outputMode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE) {
                                        palette.warningFg
                                    } else {
                                        palette.successFg
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val modes = OutputFormatMode.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            modes.forEachIndexed { idx, mode ->
                                val selected = state.outputMode == mode
                                val shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = selected,
                                    onCheckedChange = { if (it) onOutputModeChange(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    shapes = shapes,
                                    colors = ToggleButtonDefaults.tonalToggleButtonColors()
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = s.outputModeShort(mode),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (state.outputMode == OutputFormatMode.STANDARD_PDF) {
                            Text(
                                text = s.outputModeDesc(state.outputMode),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            AlgorithmToggleRow(
                                selectedAlgorithm = state.algorithm,
                                onAlgorithmChange = onAlgorithmChange
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.warningBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = s.exclusiveBannerTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.warningFg,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = s.exclusiveBannerBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.warningFg
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = s.certAlgoSectionTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AlgorithmToggleRow(
                            selectedAlgorithm = state.algorithm,
                            onAlgorithmChange = onAlgorithmChange
                        )
                    }
                }
            }

            // Section 4: Collapsible Advanced Privacy Options
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleAdvanced),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = s.advancedTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${s.outputPreviewPrefix}$previewOutputFilename",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = if (state.advancedExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = cs.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = state.advancedExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ToggleSettingLine(
                                title = s.obfuscateNameTitle,
                                subtitle = s.obfuscateNameSub,
                                checked = state.obfuscateFilename,
                                onCheckedChange = onObfuscateFilenameChange
                            )

                            if (!state.obfuscateFilename) {
                                OutlinedTextField(
                                    value = state.customOutputName,
                                    onValueChange = onCustomOutputNameChange,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    label = { Text(s.customNameLabel) },
                                    placeholder = { Text(previewOutputFilename) }
                                )
                            }

                            if (state.credentialMode == ProtectionCredentialMode.CERTIFICATE ||
                                state.outputMode == OutputFormatMode.STANDARD_PDF
                            ) {
                                ToggleSettingLine(
                                    title = s.allowPrintTitle,
                                    subtitle = s.allowPrintSub,
                                    checked = state.permissions.allowPrint,
                                    onCheckedChange = { allow ->
                                        onPermissionsChange { it.copy(allowPrint = allow) }
                                    }
                                )
                                ToggleSettingLine(
                                    title = s.allowCopyTitle,
                                    subtitle = s.allowCopySub,
                                    checked = state.permissions.allowCopyContent,
                                    onCheckedChange = { allow ->
                                        onPermissionsChange { it.copy(allowCopyContent = allow) }
                                    }
                                )
                                ToggleSettingLine(
                                    title = s.allowModifyTitle,
                                    subtitle = s.allowModifySub,
                                    checked = state.permissions.allowModify,
                                    onCheckedChange = { allow ->
                                        onPermissionsChange { it.copy(allowModify = allow) }
                                    }
                                )
                            } else {
                                Text(
                                    text = s.exclusivePolicyFootnote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showMetadataSheet) {
        MetadataReportSheet(
            entries = state.report.metadataEntries,
            willStrip = state.stripMetadata,
            onDismiss = { showMetadataSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlgorithmToggleRow(
    selectedAlgorithm: EncryptionAlgorithm,
    onAlgorithmChange: (EncryptionAlgorithm) -> Unit
) {
    val s = LocalSealStrings.current
    val algorithms = EncryptionAlgorithm.entries
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        algorithms.forEachIndexed { idx, algo ->
            val selected = selectedAlgorithm == algo
            val shapes = when (idx) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                algorithms.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selected,
                onCheckedChange = { if (it) onAlgorithmChange(algo) },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shapes = shapes,
                colors = ToggleButtonDefaults.outlinedToggleButtonColors()
            ) {
                Text(
                    text = if (algo == EncryptionAlgorithm.AES_256) s.aes256RecShort else s.aes128CompatShort,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "${selectedAlgorithm.specBadge} · ${s.algoDesc(selectedAlgorithm)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CertSelectableRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingLine(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary,
                checkedThumbColor = Color.White
            )
        )
    }
}
