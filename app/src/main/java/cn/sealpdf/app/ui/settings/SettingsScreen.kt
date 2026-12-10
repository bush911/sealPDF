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
import androidx.compose.material.icons.rounded.Language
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
import cn.sealpdf.app.data.AppLanguage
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
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.theme.LocalSealPalette
import cn.sealpdf.app.ui.theme.SEAL_PRESET_ACCENTS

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
    val s = LocalSealStrings.current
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
            title = s.settingsTitle,
            subtitle = "${s.appTitle} · SealPDF v${BuildConfig.VERSION_NAME}",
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
                            s.auditPassTitle
                        } else {
                            s.auditCountFallback(permissionAudit.first)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.successFg,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = s.auditPassBodyPrefix,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.successFg.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Group 1: Appearance & Language (BioUnlock Signature Layout)
        Column {
            GroupLabel(s.groupAppearance)
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.LightMode, label = s.labelThemeMode)
                    Spacer(modifier = Modifier.height(10.dp))
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, s.themeSystem),
                            Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, s.themeLight),
                            Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, s.themeDark)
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
                    SelectorHeader(icon = Icons.Rounded.Palette, label = s.labelThemeColor)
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
                                contentDescription = if (s.isChinese) ThemeColor.DYNAMIC.labelZh else ThemeColor.DYNAMIC.labelEn,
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
                                contentDescription = if (s.isChinese) spec.themeColor.labelZh else spec.themeColor.labelEn,
                                onClick = {
                                    onUpdateSettings { it.copy(themeColor = spec.themeColor) }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.6.dp,
                    color = cs.outlineVariant
                )

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.Language, label = s.labelLanguage)
                    Spacer(modifier = Modifier.height(10.dp))
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(AppLanguage.SYSTEM, null, s.langSystem),
                            Triple(AppLanguage.ZH, null, s.langZh),
                            Triple(AppLanguage.EN, null, s.langEn)
                        ),
                        selected = settings.language,
                        onSelected = { lang -> onUpdateSettings { it.copy(language = lang) } }
                    )
                }
            }
        }

        // Group 2: Encryption & Privacy Defaults
        Column {
            GroupLabel(s.groupSecurityDefaults)
            ExpressiveGroupCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SelectorHeader(icon = Icons.Rounded.EnhancedEncryption, label = s.labelDefaultAlgo)
                    Spacer(modifier = Modifier.height(10.dp))
                    CapsuleTileSelector(
                        options = listOf(
                            Triple(EncryptionAlgorithm.AES_256, null, s.algo256Rec),
                            Triple(EncryptionAlgorithm.AES_128, null, s.algo128Compat)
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
                    title = s.toggleFlagSecureTitle,
                    subtitle = s.toggleFlagSecureSub,
                    checked = settings.flagSecureEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(flagSecureEnabled = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.CleaningServices,
                    title = s.toggleStripMetaTitle,
                    subtitle = s.toggleStripMetaSub,
                    checked = settings.stripMetadataByDefault,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(stripMetadataByDefault = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    title = s.toggleObfuscateTitle,
                    subtitle = s.toggleObfuscateSub,
                    checked = settings.obfuscateFilenameByDefault,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(obfuscateFilenameByDefault = enabled) }
                    }
                )
                ExpressiveDivider()
                SwitchSettingsRow(
                    icon = Icons.Rounded.AutoDelete,
                    title = s.toggleAutoCleanTitle,
                    subtitle = s.toggleAutoCleanSub,
                    checked = settings.autoCleanOnStartup,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoCleanOnStartup = enabled) }
                    }
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = s.actionPurgeCacheTitle,
                    subtitle = s.actionPurgeCacheSub,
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
            GroupLabel(s.groupCertsAndHelp)
            ExpressiveGroupCard {
                ExpressiveRow(
                    icon = Icons.Rounded.Badge,
                    title = s.rowCertMgrTitle,
                    subtitle = s.settingsCertSummary(identityCount, recipientCount),
                    onClick = onOpenCertificates
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = s.rowQuickGuideTitle,
                    subtitle = s.rowQuickGuideSub,
                    onClick = { showQuickGuide = true }
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.Rounded.Info,
                    title = s.rowAboutTitle,
                    subtitle = s.settingsAboutSummary(BuildConfig.VERSION_NAME),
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
    val s = LocalSealStrings.current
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
                text = s.quickGuideTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )
            GuideStepCard(step = "1", title = s.guideStep1Title, body = s.guideStep1Body)
            GuideStepCard(step = "2", title = s.guideStep2Title, body = s.guideStep2Body)
            GuideStepCard(step = "3", title = s.guideStep3Title, body = s.guideStep3Body)
            GuideStepCard(step = "4", title = s.guideStep4Title, body = s.guideStep4Body)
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

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val s = LocalSealStrings.current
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
            title = s.aboutTitle,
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
                text = if (s.isChinese) "PDF 密匣 · SealPDF" else "SealPDF",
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
                        text = s.aboutLicenseBadge,
                        color = cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Column {
            GroupLabel(s.aboutGroupSecurity)
            ExpressiveGroupCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = s.aboutBullet1, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text(text = s.aboutBullet2, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text(text = s.aboutBullet3, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text(text = s.aboutBullet4, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }

        Column {
            GroupLabel(s.aboutGroupOpenSource)
            ExpressiveGroupCard {
                ExpressiveRow(
                    icon = Icons.Rounded.Code,
                    title = s.aboutRepoTitle,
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
