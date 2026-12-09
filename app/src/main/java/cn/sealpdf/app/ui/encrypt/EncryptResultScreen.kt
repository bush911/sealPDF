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
                    title = "封缄完成",
                    subtitle = "点击左上角返回首页，或点右侧新建",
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
                            Text("新加密", style = MaterialTheme.typography.labelMedium)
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
                            isWeChatAvailable && isExclusive -> "发送专享密匣给微信好友"
                            isWeChatAvailable && isCertMode -> "发送证书加密 PDF 给微信好友"
                            isWeChatAvailable -> "发送给微信好友"
                            isExclusive -> "分享专享密匣文件"
                            else -> "分享加密 PDF"
                        },
                        primaryIcon = Icons.AutoMirrored.Rounded.Send,
                        menuExpanded = splitMenuExpanded,
                        onPrimaryClick = onShareToWeChat,
                        onMenuExpandedChange = { splitMenuExpanded = it }
                    ) {
                        DropdownMenuItem(
                            text = { Text("另存到手机目录 (SAF)") },
                            leadingIcon = { Icon(Icons.Rounded.SaveAlt, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onSaveLocally()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("通过系统分享给其他应用") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onShareViaSystem()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("在离线沙箱中验看此加密文件") },
                            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onVerifyInStealthViewer(outcome.outputFile, outcome.outputDisplayName)
                            }
                        )
                    }

                    // Direct visible quick-action row: Offline Sandbox Verify + Save Locally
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
                                text = "离线沙箱验看",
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
                                text = "另存到手机",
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
                            text = if (state.hasSharedOnce) "发送完成 · 销毁临时副本并返回首页" else "销毁临时副本并返回首页",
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
            // Hero Verification Passed Card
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
                            isCertMode -> "证书加密完成 · 自检通过"
                            isExclusive -> "专享密匣封缄 · 自检通过"
                            else -> "加密完成 · 本地自检通过"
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
                                isCertMode -> "无私钥拒开 ✓"
                                isExclusive -> "微信/WPS 拒开 ✓"
                                else -> "无密拒开 ✓"
                            },
                            icon = Icons.Rounded.CheckCircle
                        )
                        VerificationBadgeChip(
                            label = when {
                                isCertMode -> "PKCS#7 验通 ✓"
                                isExclusive -> "GCM 防篡改验通 ✓"
                                else -> "口令验通 ✓"
                            },
                            icon = Icons.Rounded.CheckCircle
                        )
                        if (outcome.stripMetadataEnabled) {
                            VerificationBadgeChip(
                                label = "元数据已净空 ✓",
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

            // Credential Card: Either Password Quick-Copy OR Certificate Recipients Summary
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
                                text = "已授权证书接收人（无需发送口令）",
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
                                    text = "打开口令",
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
                                    contentDescription = "显示或隐藏口令"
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
                                        onShowMessage("口令已安全复制（系统悬浮预览已屏蔽）")
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("复制口令")
                                }
                            }
                        }
                    }
                }
            }

            // Summary + Security Reminder Card
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "文件与净化摘要",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            append("共 ${outcome.pageCount} 页 · ${formatFileSize(outcome.outputSizeBytes)} · 耗时 ${outcome.durationMs} ms\n")
                            if (outcome.stripMetadataEnabled) {
                                val s = outcome.sanitizationReport
                                if (s.totalRemovedItems > 0) {
                                    append("已彻底剥离 ${s.totalRemovedItems} 项隐私痕迹")
                                    if (s.removedKeysPreview.isNotEmpty()) {
                                        append("（含 ${s.removedKeysPreview.take(4).joinToString("、")}）")
                                    }
                                    append("，并已全量重写丢弃历史增量记录。")
                                } else {
                                    append("原文件未检出显式元数据，已执行全量重写以清除潜在历史记录。")
                                }
                            } else {
                                append("已按你的配置保留原有元数据。")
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
                                text = "发送与打开指引",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.warningFg,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    isCertMode ->
                                        "此 PDF 已采用公钥证书加密，可直接发送微信无需额外传口令。接收方用 PDF 密匣（本机免口令自动匹配私钥）或 PC 端 Adobe Acrobat / Foxit（导入对应 .p12）即可直接阅读。"
                                    isExclusive ->
                                        "请勿把口令明文发在同一个微信聊天窗口。此 .sealpdf 文件微信与任何第三方软件均无法打开，安卓接收方点「用其他应用打开 → PDF 密匣」即可在防截屏零联网沙箱中阅读。"
                                    else ->
                                        "请勿把口令明文发在同一个微信聊天窗口，建议通过电话、短信或口头告知。苹果接收方可在微信直接打开或点「用其他应用打开 → 图书/文件」；安卓可用本应用离线防截屏打开。"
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
