package cn.sealpdf.app.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cn.sealpdf.app.core.crypto.StoredIdentityCert
import cn.sealpdf.app.ui.components.ExpressiveDivider
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveRow
import cn.sealpdf.app.ui.components.ExpressiveTopBar
import cn.sealpdf.app.ui.components.ZeroNetworkShieldPill
import cn.sealpdf.app.ui.i18n.LocalSealStrings
import cn.sealpdf.app.ui.theme.MonoCodeStyle
import java.io.File

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StealthViewerScreen(
    state: StealthViewerUiState,
    identities: List<StoredIdentityCert>,
    onSubmitPassword: (String) -> Unit,
    onUnlockWithIdentity: (StoredIdentityCert, String?) -> Unit,
    onRetryAutoCertMatch: () -> Unit,
    onOpenCertificateManager: () -> Unit,
    onRenderPage: suspend (Int, Int) -> Bitmap?,
    onEncryptPlaintextPdf: (File, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalSealStrings.current
    when (state) {
        StealthViewerUiState.Closed -> Unit

        is StealthViewerUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LoadingIndicator(modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = s.viewerLoadingTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        is StealthViewerUiState.PasswordPrompt -> {
            StealthPasswordPromptView(
                state = state,
                onSubmitPassword = onSubmitPassword,
                onClose = onClose,
                modifier = modifier
            )
        }

        is StealthViewerUiState.CertificatePrompt -> {
            StealthCertificatePromptView(
                state = state,
                identities = identities,
                onUnlockWithIdentity = onUnlockWithIdentity,
                onRetryAutoCertMatch = onRetryAutoCertMatch,
                onOpenCertificateManager = onOpenCertificateManager,
                onClose = onClose,
                modifier = modifier
            )
        }

        is StealthViewerUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ExpressiveGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = s.viewerErrorTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onClose,
                            shape = CircleShape
                        ) {
                            Text(s.closeAndReturn)
                        }
                    }
                }
            }
        }

        is StealthViewerUiState.Viewing -> {
            StealthPdfReaderContent(
                state = state,
                onRenderPage = onRenderPage,
                onEncryptPlaintextPdf = onEncryptPlaintextPdf,
                onClose = onClose,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StealthCertificatePromptView(
    state: StealthViewerUiState.CertificatePrompt,
    identities: List<StoredIdentityCert>,
    onUnlockWithIdentity: (StoredIdentityCert, String?) -> Unit,
    onRetryAutoCertMatch: () -> Unit,
    onOpenCertificateManager: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val s = LocalSealStrings.current
    var passwordPromptTarget by remember { mutableStateOf<StoredIdentityCert?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ExpressiveTopBar(
            title = s.viewerCertTopTitle,
            subtitle = s.viewerCertTopSub,
            onBack = onClose
        )

        ExpressiveGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                ZeroNetworkShieldPill(label = s.viewerCertShield)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = state.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = s.viewerCertDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (!state.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (identities.isEmpty()) {
            ExpressiveGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = s.viewerNoP12Title,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.viewerNoP12Body,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenCertificateManager,
                        shape = CircleShape
                    ) {
                        Text(s.viewerGoImportP12Btn)
                    }
                }
            }
        } else {
            ExpressiveGroupCard {
                identities.forEachIndexed { idx, identity ->
                    if (idx > 0) ExpressiveDivider()
                    ExpressiveRow(
                        icon = Icons.Rounded.Key,
                        title = identity.label,
                        subtitle = s.viewerCertItemSub(
                            autoUnlock = identity.autoUnlockEnabled,
                            fpPrefix = identity.sha256Fingerprint.take(14)
                        ),
                        enabled = !state.isUnlocking,
                        onClick = {
                            if (identity.autoUnlockEnabled) {
                                onUnlockWithIdentity(identity, null)
                            } else {
                                passwordPromptTarget = identity
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCertificateManager,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text(s.viewerImportNewP12Btn)
                }
                FilledTonalButton(
                    onClick = onRetryAutoCertMatch,
                    enabled = !state.isUnlocking,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text(s.viewerAutoMatchBtn)
                }
            }
        }
    }

    passwordPromptTarget?.let { target ->
        var pwd by remember { mutableStateOf("") }
        var show by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { passwordPromptTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.viewerP12DialogTitle(target.label)) },
            text = {
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(s.viewerEnterP12PwdLabel) },
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password
                    ),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(
                                imageVector = if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = target
                        passwordPromptTarget = null
                        onUnlockWithIdentity(chosen, pwd)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(s.viewerUnlockDocBtn) }
            },
            dismissButton = {
                TextButton(onClick = { passwordPromptTarget = null }) { Text(s.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StealthPasswordPromptView(
    state: StealthViewerUiState.PasswordPrompt,
    onSubmitPassword: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var password by remember(state.stagedFile) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val s = LocalSealStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        ExpressiveTopBar(
            title = s.viewerPwdTopTitle,
            subtitle = s.viewerPwdTopSub,
            onBack = onClose
        )

        Spacer(modifier = Modifier.weight(1f))

        ExpressiveGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                ZeroNetworkShieldPill(
                    label = if (state.isExclusiveContainer) s.viewerPwdShieldExclusive else s.viewerPwdShieldStandard
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = state.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (state.isExclusiveContainer) s.viewerPwdDescExclusive else s.viewerPwdDescStandard,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isUnlocking,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = if (visible) MonoCodeStyle else MaterialTheme.typography.bodyLarge,
                    label = { Text(s.viewerEnterOpenPwdLabel) },
                    isError = state.wrongPassword,
                    supportingText = if (state.wrongPassword) {
                        { Text(s.viewerWrongPwdHint) }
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
                        onDone = { if (password.isNotEmpty()) onSubmitPassword(password) }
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

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = { onSubmitPassword(password) },
                    enabled = password.isNotEmpty() && !state.isUnlocking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape
                ) {
                    if (state.isUnlocking) {
                        LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.viewerDecryptingBtn)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.viewerDecryptReadBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1.3f))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StealthPdfReaderContent(
    state: StealthViewerUiState.Viewing,
    onRenderPage: suspend (Int, Int) -> Bitmap?,
    onEncryptPlaintextPdf: (File, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val s = LocalSealStrings.current
    val listState = rememberLazyListState()
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val currentPage by remember {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceIn(1, state.pageCount.coerceAtLeast(1)) }
    }

    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 3.5f)
        scale = nextScale
        offset = if (nextScale > 1.02f) {
            val maxPan = (nextScale - 1f) * 420f
            Offset(
                x = (offset.x + panChange.x).coerceIn(-maxPan, maxPan),
                y = (offset.y + panChange.y).coerceIn(-maxPan, maxPan)
            )
        } else {
            Offset.Zero
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = cs.background,
        topBar = {
            Surface(
                color = cs.surface,
                border = BorderStroke(0.6.dp, cs.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    ExpressiveTopBar(
                        title = state.displayName,
                        subtitle = s.viewerTopSubtitle(
                            page = currentPage,
                            total = state.pageCount,
                            isCert = state.isCertificateEncrypted,
                            certLabel = state.unlockedByCertLabel,
                            isExclusive = state.isExclusiveContainer
                        ),
                        onBack = onClose,
                        actions = {
                            if (scale > 1.05f) {
                                IconButton(
                                    onClick = {
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                                ) {
                                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = null)
                                }
                            }
                            if (!state.wasEncrypted) {
                                FilledTonalButton(
                                    onClick = { onEncryptPlaintextPdf(state.stagedFile, state.displayName) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(s.viewerEncryptShortBtn, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = cs.surface,
                border = BorderStroke(0.6.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = cs.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            state.isCertificateEncrypted -> s.viewerBottomCert
                            state.isExclusiveContainer -> s.viewerBottomExclusive
                            state.wasEncrypted -> s.viewerBottomEncrypted
                            else -> s.viewerBottomPlain
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(cs.surfaceContainerHigh)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.0f
                            }
                        }
                    )
                }
                .then(
                    if (scale > 1.02f) {
                        Modifier.transformable(state = transformableState)
                    } else {
                        Modifier
                    }
                )
        ) {
            val density = LocalDensity.current
            val renderWidthPx = with(density) { (maxWidth.toPx() * 1.6f).toInt().coerceIn(800, 2000) }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    count = state.pageCount,
                    key = { it }
                ) { pageIndex ->
                    PdfPageCard(
                        pageIndex = pageIndex,
                        totalPages = state.pageCount,
                        renderWidthPx = renderWidthPx,
                        onRenderPage = onRenderPage
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PdfPageCard(
    pageIndex: Int,
    totalPages: Int,
    renderWidthPx: Int,
    onRenderPage: suspend (Int, Int) -> Bitmap?
) {
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pageIndex, renderWidthPx) {
        bitmap = onRenderPage(pageIndex, renderWidthPx)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        val current = bitmap
        if (current != null && !current.isRecycled) {
            Box {
                Image(
                    bitmap = current.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${pageIndex + 1} / $totalPages",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.71f),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(modifier = Modifier.size(36.dp))
            }
        }
    }
}
