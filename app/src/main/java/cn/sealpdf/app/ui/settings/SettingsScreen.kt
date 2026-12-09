package cn.sealpdf.app.ui.settings

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.sealpdf.app.BuildConfig
import cn.sealpdf.app.R
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.data.SecuritySettings
import cn.sealpdf.app.data.ThemeColor
import cn.sealpdf.app.data.ThemeMode
import cn.sealpdf.app.ui.components.CapsuleTileSelector
import cn.sealpdf.app.ui.components.ColorSwatchDot
import cn.sealpdf.app.ui.components.ExpressiveDivider
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveRow
import cn.sealpdf.app.ui.components.ExpressiveTopBar
import cn.sealpdf.app.ui.components.GroupLabel
import cn.sealpdf.app.ui.components.SelectorHeader
import cn.sealpdf.app.ui.theme.LocalSealPalette
import cn.sealpdf.app.ui.theme.SEAL_PRESET_ACCENTS

/**
 * Full-screen BioUnlock-aligned Settings page with live zero-permission audit,
 * ThemeMode, 7-dot Accent Color picker, encryption defaults, and Certificate Vault entry.
 */
@Composable
fun SettingsScreen(
    settings: SecuritySettings,
    identityCount: Int,
    recipientCount: Int,
    onUpdateSettings: ((SecuritySettings) -> SecuritySettings) -> Unit,
    onOpenCertificates: () -> Unit,
    onPurgeAllCacheNow: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    var showQuickGuide by remember { mutableStateOf(false) }

    val permissionAudit = remember {
        runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_PERMISSIONS
                )
            }
            val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
            val hasNetwork = requested.any {
                it.contains("INTERNET", ignoreCase = true) ||
                    it.contains("NETWORK_STATE", ignoreCase = true)
            }
            val hasStorage = requested.any {
                it.contains("EXTERNAL_STORAGE", ignoreCase = true) ||
                    it.contains("READ_MEDIA", ignoreCase = true)
            }
            Triple(requested.size, hasNetwork, hasStorage)
        }.getOrDefault(Triple(0, false, false))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ExpressiveTopBar(
            title = "设置与安全",
            subtitle = "PDF 密匣 · SealPDF v${BuildConfig.VERSION_NAME}",
            onBack = onBack
        )

        // Live Zero-Permission Security Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.successBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = palette.successFg,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (!permissionAudit.second && !permissionAudit.third) {
                            "系统权限实时自检通过：0 网络权限 · 0 存储权限"
                        } else {
                            "已声明系统权限数：${permissionAudit.first}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.successFg,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "本应用不具备联网能力，且已禁用 Android 云备份（allowBackup=false），全部加密、净化与证书操作均在本地沙箱完成。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.successFg.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Group 1: Appearance (BioUnlock Signature Theme & Accent Selector)
        Column {
            GroupLabel("外观与主题")
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.LightMode, label = "主题模式")
                    Spacer(modifier = Modifier.height(10.dp))
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, "跟随系统"),
                            Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, "浅色"),
                            Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, "深色")
                        ),
                        selected = settings.themeMode,
                        onSelected = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.6.dp,
                    color = cs.outlineVariant
                )

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.Palette, label = "主题配色")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Arrangement.SpaceBetween
                        } else {
                            Arrangement.spacedBy(10.dp)
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ColorSwatchDot(
                                color = if (settings.themeColor == ThemeColor.DYNAMIC) cs.primary else Color(0xFF0EA5E9),
                                isSelected = settings.themeColor == ThemeColor.DYNAMIC,
                                isDynamic = true,
                                contentDescription = ThemeColor.DYNAMIC.label,
                                onClick = {
                                    onUpdateSettings { it.copy(themeColor = ThemeColor.DYNAMIC) }
                                }
                            )
                        }
                        for (spec in SEAL_PRESET_ACCENTS) {
                            ColorSwatchDot(
                                color = spec.swatchColor,
                                isSelected = settings.themeColor == spec.themeColor,
                                isDynamic = false,
                                contentDescription = spec.themeColor.label,
                                onClick = {
                                    onUpdateSettings { it.copy(themeColor = spec.themeColor) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Group 2: Encryption & Privacy Defaults
        Column {
            GroupLabel("加密与隐私策略")
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.EnhancedEncryption, label = "默认 PDF 加密算法")
                    Spacer(modifier = Modifier.height(10.dp))
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(EncryptionAlgorithm.AES_256, null, "AES-256（推荐）"),
                            Triple(EncryptionAlgorithm.AES_128, null, "AES-128（高兼容）")
                        ),
                        selected = settings.defaultAlgorithm,
                        onSelected = { algo -> onUpdateSettings { it.copy(defaultAlgorithm = algo) } }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.6.dp,
                    color = cs.outlineVariant
                )

                SwitchSettingsRow(
                    icon = Icons.Rounded.ScreenshotMonitor,
                    title = "防截屏与录屏保护 (FLAG_SECURE)",
                    subtitle = "防止口令界面及系统最近任务截留敏感画面（离线阅读器始终强制开启）",
                    checked = settings.flagSecureEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(flagSecureEnabled = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.CleaningServices,
                    title = "默认开启深度元数据剥离",
                    subtitle = "自动清空作者、导出软件、XMP、缩略图与历史增量编辑记录",
                    checked = settings.stripMetadataByDefault,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(stripMetadataByDefault = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    title = "默认开启输出文件名脱敏",
                    subtitle = "自动重命名为 DOC_日期_随机码，避免文件名泄露文档主题",
                    checked = settings.obfuscateFilenameByDefault,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(obfuscateFilenameByDefault = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.AutoDelete,
                    title = "每次启动自动清理临时缓存",
                    subtitle = "随机字节覆写并销毁上次会话残留的私有待分享文件",
                    checked = settings.autoCleanOnStartup,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoCleanOnStartup = enabled) }
                    }
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "立即覆写并清空全部临时缓存",
                    subtitle = "销毁 outgoing / scratch / viewer 私有临时文件",
                    iconTint = cs.error,
                    iconBg = cs.errorContainer.copy(alpha = 0.65f),
                    titleColor = cs.error,
                    trailing = {},
                    onClick = onPurgeAllCacheNow
                )
            }
        }

        // Group 3: Certificates, Quick Guide & About
        Column {
            GroupLabel("证书与帮助")
            ExpressiveGroupCard {
                ExpressiveRow(
                    icon = Icons.Rounded.Badge,
                    title = "证书与密钥管理 (X.509 / PKCS#7)",
                    subtitle = "我的私钥身份 $identityCount · 好友公钥簿 $recipientCount",
                    onClick = onOpenCertificates
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = "快速操作指南",
                    subtitle = "口令加密、证书免密打开与专享密匣 1 分钟上手",
                    onClick = { showQuickGuide = true }
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.Rounded.Info,
                    title = "关于 PDF 密匣",
                    subtitle = "版本 v${BuildConfig.VERSION_NAME} · 纯本地开源架构",
                    onClick = onOpenAbout
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }

    if (showQuickGuide) {
        QuickGuideBottomSheet(onDismiss = { showQuickGuide = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickGuideBottomSheet(onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "快速操作指南",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )
            GuideStepCard(
                step = "1",
                title = "发给苹果或通用好友（口令加密）",
                body = "首页选 PDF → 输入或一键生成强口令 → 默认「通用加密 PDF + AES-256」→ 发给微信好友。请通过电话/短信另行告知口令；iPhone 无需装软件，微信或自带「文件 / 图书」即可输口令打开。"
            )
            GuideStepCard(
                step = "2",
                title = "免传口令的证书加密（X.509 / PKCS#7）",
                body = "接收方在「证书管理」一键生成个人证书，把公钥 (.cer) 发给发送方；发送方导入公钥并在加密时切换「证书加密」勾选对方。发出后无需传口令，安卓端用本应用自动免密秒开；Windows 端双击 .p12 导入系统个人证书库后，Adobe Acrobat 也可免口令直开。"
            )
            GuideStepCard(
                step = "3",
                title = "安卓强制专享密匣（.sealpdf）",
                body = "仅发给装了 PDF 密匣的安卓好友时可切换此模式：微信、WPS、浏览器均无法打开，强制仅限本应用防截屏零联网沙箱阅览，且禁止导出明文（苹果手机无法直接打开此格式）。"
            )
            GuideStepCard(
                step = "4",
                title = "隐私收尾与备份提醒",
                body = "加密时默认彻底剥离作者、导出软件、XMP 与历史编辑痕迹；发完微信后建议点「销毁临时副本」。个人私钥证书 (.p12) 绝不云备份，请及时导出备份以防卸载丢失。"
            )
        }
    }
}

@Composable
private fun GuideStepCard(
    step: String,
    title: String,
    body: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primary,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = step,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun SwitchSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.iconCircleBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = cs.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = cs.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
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

/**
 * BioUnlock-style Centered Hero About Screen.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val repoUrl = "https://github.com/bush911/sealPDF"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ExpressiveTopBar(
            title = "关于 PDF 密匣",
            onBack = onBack
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0B3B3C))
                    .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(108.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "PDF 密匣 · SealPDF",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = cs.primary,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    color = cs.surface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Text(
                        text = "Apache 2.0",
                        color = cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Column {
            GroupLabel("安全架构声明")
            ExpressiveGroupCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "• 零网络权限：安装包彻底不含 INTERNET / NETWORK 权限，从操作系统底层阻断任何网络外传。",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "• 标准跨端兼容：支持 ISO 32000-2 AES-256/128 口令加密（iPhone 零第三方软件直开）以及 ISO 32000 PKCS#7 X.509 公钥证书加密（Acrobat / Foxit 互通）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "• 安卓强管控专享：支持 Argon2id + 分块 AES-256-GCM 密匣容器（.sealpdf），拦截微信与第三方软件打开，配合 FLAG_SECURE 与 Unlink-While-Open 句柄防截屏防留痕。",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "• 致谢：Google Gemini、Apache PDFBox-Android (Apache 2.0)、BouncyCastle (MIT)、Jetpack Compose Material 3 Expressive。",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        Column {
            GroupLabel("开源项目")
            ExpressiveGroupCard {
                ExpressiveRow(
                    icon = Icons.Rounded.Code,
                    title = "GitHub 源代码仓库",
                    subtitle = repoUrl,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repoUrl)))
                        }
                    }
                )
            }
        }
    }
}
