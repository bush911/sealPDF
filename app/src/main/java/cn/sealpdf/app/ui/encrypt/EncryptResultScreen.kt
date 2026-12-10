package cn.sealpdf.app.ui.encrypt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.share.WeChatShareHelper
import cn.sealpdf.app.ui.components.ExpressiveDivider
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveSplitShareButton
import cn.sealpdf.app.ui.components.ExpressiveTopBar
import cn.sealpdf.app.ui.components.VerificationBadgeChip
import cn.sealpdf.app.ui.components.formatFileSize
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.theme.LocalSealPalette
import cn.sealpdf.app.ui.theme.MonoCodeStyle
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncryptResultScreen(
    state: EncryptUiState.Result,
    onReturnHome: () -> Unit,
    onNewEncrypt: () -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onShareToWeChat: () -> Unit,
    onShareViaSystem: () -> Unit,
    onSaveLocally: () -> Unit,
    onVerifyInStealthViewer: (File, String) -> Unit,
    onBurnAndReturnHome: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    val s = LocalSealStrings.current
    val scrollState = rememberScrollState()
    var splitMenuExpanded by remember { mutableStateOf(false) }

    val outcome = state.outcome
    val isCertMode = outcome.credentialMode == ProtectionCredentialMode.CERTIFICATE
    val isExclusive = outcome.outputMode == OutputFormatMode.SEALPDF_EXCLUSIVE
    val isWeChatAvailable = remember { WeChatShareHelper.isWeChatInstalled(context) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = cs.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                ExpressiveTopBar(
                    title = s.resultTopTitle,
                    subtitle = s.resultTopSub,
                    onBack = onReturnHome,
                    actions = {
                        FilledTonalButton(
                            onClick = onNewEncrypt,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.resultNewBtn, style = MaterialTheme.typography.labelMedium)
                        }
                    }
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
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveSplitShareButton(
                        primaryLabel = when {
                            isWeChatAvailable && isExclusive -> s.shareWeChatExclusive
                            isWeChatAvailable && isCertMode -> s.shareWeChatCert
                            isWeChatAvailable -> s.shareWeChatStandard
                            isExclusive -> s.shareGenericExclusive
                            else -> s.shareGenericStandard
                        },
                        primaryIcon = Icons.AutoMirrored.Rounded.Send,
                        menuExpanded = splitMenuExpanded,
                        onPrimaryClick = onShareToWeChat,
                        onMenuExpandedChange = { splitMenuExpanded = it }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.menuSaveSaf) },
                            leadingIcon = { Icon(Icons.Rounded.SaveAlt, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onSaveLocally()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(s.menuSystemShare) },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onShareViaSystem()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(s.menuVerifySandbox) },
                            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onVerifyInStealthViewer(outcome.outputFile, outcome.outputDisplayName)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onVerifyInStealthViewer(outcome.outputFile, outcome.outputDisplayName) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.btnVerifySandbox,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onSaveLocally,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.btnSaveToDevice,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onBurnAndReturnHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.hasSharedOnce) s.btnBurnAfterShare else s.btnBurnAndHome,
                            style = MaterialTheme.typography.labelMedium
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
            ExpressiveGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = when {
                            isCertMode -> s.resultHeroCert
                            isExclusive -> s.resultHeroExclusive
                            else -> s.resultHeroStandard
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = outcome.outputDisplayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VerificationBadgeChip(
                            label = when {
                                isCertMode -> s.badgeNoKeyReject
                                isExclusive -> s.badgeWeChatReject
                                else -> s.badgeNoPwdReject
                            },
                            icon = Icons.Rounded.CheckCircle
                        )
                        VerificationBadgeChip(
                            label = when {
                                isCertMode -> s.badgePkcs7Ok
                                isExclusive -> s.badgeGcmOk
                                else -> s.badgePwdOk
                            },
                            icon = Icons.Rounded.CheckCircle
                        )
                        if (outcome.stripMetadataEnabled) {
                            VerificationBadgeChip(
                                label = s.badgeMetaClean,
                                icon = Icons.Rounded.CleaningServices
                            )
                        }
                        VerificationBadgeChip(
                            label = outcome.verification.specLabel,
                            icon = Icons.Rounded.VerifiedUser
                        )
                    }
                }
            }

            if (isCertMode) {
                ExpressiveGroupCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = s.authorizedRecipientsTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            outcome.recipientNames.forEach { name ->
                                Surface(
                                    shape = CircleShape,
                                    color = palette.successBg
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.successFg,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!state.passwordUsed.isNullOrEmpty()) {
                ExpressiveGroupCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.openPasswordTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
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

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (state.passwordVisible) {
                                        state.passwordUsed
                                    } else {
                                        "•".repeat(state.passwordUsed.length.coerceIn(6, 18))
                                    },
                                    style = MonoCodeStyle,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = {
                                        WeChatShareHelper.copySensitivePassword(context, state.passwordUsed)
                                        onShowMessage(s.copyPasswordToast)
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.copyPasswordBtn)
                                }
                            }
                        }
                    }
                }
            }

            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = s.summaryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            append(
                                s.resultStatsLine(
                                    outcome.pageCount,
                                    formatFileSize(outcome.outputSizeBytes),
                                    outcome.durationMs
                                )
                            )
                            if (outcome.stripMetadataEnabled) {
                                val rep = outcome.sanitizationReport
                                if (rep.totalRemovedItems > 0) {
                                    append(s.resultRemovedMetaText(rep.totalRemovedItems, rep.removedKeysPreview))
                                } else {
                                    append(s.summaryMetaCleanEmpty)
                                }
                            } else {
                                append(s.summaryMetaKept)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    state.savedToDeviceMessage?.let { savedMsg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "✓ $savedMsg",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary
                        )
                    }
                }

                ExpressiveDivider()

                Surface(
                    color = palette.warningBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = palette.warningFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = s.guidanceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.warningFg,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    isCertMode -> s.guidanceCert
                                    isExclusive -> s.guidanceExclusive
                                    else -> s.guidanceStandard
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warningFg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
