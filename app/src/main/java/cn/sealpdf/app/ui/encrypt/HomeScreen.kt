package cn.sealpdf.app.ui.encrypt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cn.sealpdf.app.ui.components.ExpressiveDivider
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveRow
import cn.sealpdf.app.ui.components.GroupLabel
import cn.sealpdf.app.ui.components.ZeroNetworkShieldPill
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.theme.LocalSealPalette

@Composable
fun HomeScreen(
    identityCount: Int,
    recipientCount: Int,
    onPickPdfToEncrypt: () -> Unit,
    onPickPdfToViewOffline: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    val s = LocalSealStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = s.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground
                )
                Text(
                    text = s.appSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onOpenCertificates,
                    shape = CircleShape,
                    color = cs.surface,
                    border = BorderStroke(0.8.dp, cs.outlineVariant),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = s.cdCertManager,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = cs.surface,
                    border = BorderStroke(0.8.dp, cs.outlineVariant),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = s.cdSettings,
                            tint = cs.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            ZeroNetworkShieldPill(
                label = s.homeShieldBadge,
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(0.8.dp, cs.outlineVariant),
            onClick = onPickPdfToEncrypt
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = palette.cardAccentWash,
                        radius = size.minDimension * 0.50f,
                        center = Offset(size.width * 0.90f, size.height * 0.12f)
                    )
                    drawCircle(
                        color = palette.cardAccentWash.copy(alpha = palette.cardAccentWash.alpha * 0.65f),
                        radius = size.minDimension * 0.34f,
                        center = Offset(size.width * 0.10f, size.height * 0.90f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(cs.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = cs.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = s.homeHeroTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = s.homeHeroSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onPickPdfToEncrypt,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.homePickPdfBtn,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            GroupLabel(s.homeGroupTitle)
            ExpressiveGroupCard {
                ExpressiveRow(
                    icon = Icons.Rounded.Visibility,
                    title = s.homeOfflineReaderTitle,
                    subtitle = s.homeOfflineReaderSub,
                    onClick = onPickPdfToViewOffline
                )
                ExpressiveDivider()
                ExpressiveRow(
                    icon = Icons.Rounded.Badge,
                    title = s.homeCertTitle,
                    subtitle = s.homeCertSummary(identityCount, recipientCount),
                    onClick = onOpenCertificates
                )
                ExpressiveDivider()
                CapabilityLine(
                    icon = Icons.Rounded.PhoneIphone,
                    title = s.homeAppleMetaTitle,
                    subtitle = s.homeAppleMetaSub
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun CapabilityLine(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}
