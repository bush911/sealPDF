package cn.sealpdf.app.ui.certs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import cn.sealpdf.app.core.crypto.CertificateVault
import cn.sealpdf.app.core.crypto.StoredIdentityCert
import cn.sealpdf.app.core.crypto.StoredRecipientCert
import cn.sealpdf.app.core.share.WeChatShareHelper
import cn.sealpdf.app.ui.components.CapsuleTileSelector
import cn.sealpdf.app.ui.components.ExpressiveGroupCard
import cn.sealpdf.app.ui.components.ExpressiveTopBar
import cn.sealpdf.app.ui.components.GroupLabel
import cn.sealpdf.app.ui.theme.LocalSealPalette
import cn.sealpdf.app.ui.theme.MonoCodeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CertTab { RECIPIENTS, IDENTITIES }

@Composable
fun CertificateManagerScreen(
    vault: CertificateVault,
    identities: List<StoredIdentityCert>,
    recipients: List<StoredRecipientCert>,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current

    var activeTab by remember { mutableStateOf(CertTab.IDENTITIES) }
    var showGenerateDialog by remember { mutableStateOf(false) }
    var pendingP12Bytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingExportP12Identity by remember { mutableStateOf<StoredIdentityCert?>(null) }
    var deleteIdentityTarget by remember { mutableStateOf<StoredIdentityCert?>(null) }
    var deleteRecipientTarget by remember { mutableStateOf<StoredRecipientCert?>(null) }

    val importRecipientCerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("无法读取证书文件")
                        vault.importRecipientCertificate(bytes)
                    }
                }
                res.onSuccess { added ->
                    activeTab = CertTab.RECIPIENTS
                    onShowMessage("已导入接收人公钥：${added.label}")
                }.onFailure { err ->
                    onShowMessage("导入公钥失败：${err.localizedMessage ?: "非有效 X.509 .cer/.pem 文件"}")
                }
            }
        }
    }

    val importP12Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }.getOrNull()
                }
                if (bytes != null && bytes.isNotEmpty()) {
                    pendingP12Bytes = bytes
                } else {
                    onShowMessage("无法读取该 .p12/.pfx 文件")
                }
            }
        }
    }

    val exportP12Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-pkcs12")
    ) { uri: Uri? ->
        val identity = pendingExportP12Identity
        pendingExportP12Identity = null
        if (uri != null && identity != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    WeChatShareHelper.copyFileToUri(context, vault.getIdentityP12File(identity), uri)
                }
                res.onSuccess { onShowMessage("已导出 .p12 私钥备份（可导入电脑 Acrobat / Foxit）") }
                    .onFailure { onShowMessage("导出失败：${it.localizedMessage ?: "无写入权限"}") }
            }
        }
    }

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
            title = "证书与密钥管理",
            subtitle = "ISO 32000 PKCS#7 · 公钥上锁 / 私钥免口令解锁",
            onBack = onBack
        )

        // Concise workflow card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardAccentWash,
            border = BorderStroke(0.8.dp, cs.primary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "免口令证书加密怎么用？",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "① 接收方在「我的证书」一键生成证书，把公钥 (.cer) 微信发给你；\n② 你在「好友公钥簿」导入对方 .cer，加密时选择「证书加密」并勾选对方；\n③ 发过去后无需再传文档口令，对方用 PDF 密匣（或电脑 Acrobat / Foxit 导入 .p12）即可直接打开。",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }

        // Tab Switcher
        CapsuleTileSelector(
            options = listOf(
                Triple(CertTab.IDENTITIES, Icons.Rounded.Badge, "我的证书 (${identities.size})"),
                Triple(CertTab.RECIPIENTS, Icons.Rounded.Key, "好友公钥簿 (${recipients.size})")
            ),
            selected = activeTab,
            onSelected = { activeTab = it }
        )

        if (activeTab == CertTab.IDENTITIES) {
            // Identity Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showGenerateDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("一键生成证书", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        importP12Launcher.launch(
                            arrayOf("application/x-pkcs12", "application/octet-stream", "*/*")
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("导入 .p12", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (identities.isEmpty()) {
                EmptyCertCard(
                    title = "还没有个人私钥证书",
                    subtitle = "点击上方「一键生成证书」即可在本地生成标准 RSA-2048 X.509 密钥对。私钥严格留在本机（禁用云备份），公钥 .cer 可放心发给好友用于给你加密 PDF。"
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GroupLabel("本机私钥身份（用于打开证书加密的 PDF）")
                    identities.forEach { identity ->
                        IdentityCertCard(
                            identity = identity,
                            onSharePublicCer = {
                                scope.launch {
                                    val staged = withContext(Dispatchers.IO) {
                                        vault.stagePublicCerForShare(identity)
                                    }
                                    WeChatShareHelper.shareToWeChatOrChooser(
                                        context = context,
                                        encryptedFile = staged,
                                        displayName = staged.name,
                                        mimeType = "application/x-x509-ca-cert",
                                        preferDirectWeChat = true
                                    )
                                }
                            },
                            onExportP12 = {
                                pendingExportP12Identity = identity
                                exportP12Launcher.launch("${identity.label}_私钥备份.p12")
                            },
                            onDelete = { deleteIdentityTarget = identity }
                        )
                    }
                }
            }
        } else {
            // Recipient Public Cert Actions
            Button(
                onClick = {
                    importRecipientCerLauncher.launch(
                        arrayOf(
                            "application/x-x509-ca-cert",
                            "application/pkix-cert",
                            "application/x-pem-file",
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("导入好友公钥证书 (.cer / .crt / .pem)", style = MaterialTheme.typography.labelLarge)
            }

            if (recipients.isEmpty()) {
                EmptyCertCard(
                    title = "好友公钥簿为空",
                    subtitle = "让好友导出他们的 .cer 公钥发给你后，点上方按钮导入这里。公钥仅用于加密，可安全存放在列表中反复使用。"
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GroupLabel("已导入接收人公钥（加密时可多选）")
                    recipients.forEach { rec ->
                        RecipientCertCard(
                            recipient = rec,
                            onDelete = { deleteRecipientTarget = rec }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Dialog 1: Generate New Self-Signed Identity
    if (showGenerateDialog) {
        GenerateIdentityDialog(
            onDismiss = { showGenerateDialog = false },
            onConfirm = { name, pwd, autoUnlock ->
                showGenerateDialog = false
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            vault.generateAndStoreIdentity(
                                displayName = name,
                                pkcs12Password = pwd,
                                enablePasswordlessAutoUnlock = autoUnlock
                            )
                        }
                    }
                    res.onSuccess { created ->
                        onShowMessage("已生成个人证书「${created.label}」，现在可把 .cer 公钥发给好友")
                    }.onFailure { err ->
                        onShowMessage("生成证书失败：${err.localizedMessage ?: "未知错误"}")
                    }
                }
            }
        )
    }

    // Dialog 2: Import Existing .p12/.pfx Password Prompt
    val p12Bytes = pendingP12Bytes
    if (p12Bytes != null) {
        ImportP12PasswordDialog(
            onDismiss = { pendingP12Bytes = null },
            onConfirm = { label, pwd, autoUnlock ->
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            vault.importPkcs12Identity(
                                pkcs12Bytes = p12Bytes,
                                pkcs12Password = pwd,
                                customLabel = label.takeIf { it.isNotBlank() },
                                enablePasswordlessAutoUnlock = autoUnlock
                            )
                        }
                    }
                    res.onSuccess { imported ->
                        pendingP12Bytes = null
                        activeTab = CertTab.IDENTITIES
                        onShowMessage("已导入私钥身份：${imported.label}")
                    }.onFailure { err ->
                        onShowMessage("导入 .p12 失败：密码错误或文件损坏（${err.localizedMessage ?: ""}）")
                    }
                }
            }
        )
    }

    // Confirm Delete Identity
    deleteIdentityTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteIdentityTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("删除我的私钥证书？") },
            text = {
                Text("删除「${target.label}」后，如果你没有导出过 .p12 备份，今后将无法打开用此证书加密过的 PDF 文档。确定删除吗？")
            },
            confirmButton = {
                Button(
                    onClick = {
                        vault.deleteIdentity(target.id)
                        deleteIdentityTarget = null
                        onShowMessage("已安全删除私钥证书")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("确认删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteIdentityTarget = null }) { Text("取消") }
            }
        )
    }

    // Confirm Delete Recipient
    deleteRecipientTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteRecipientTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("移除好友公钥？") },
            text = { Text("确定从公钥簿中移除「${target.label}」吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        vault.deleteRecipient(target.id)
                        deleteRecipientTarget = null
                        onShowMessage("已移除接收人公钥")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("移除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteRecipientTarget = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun IdentityCertCard(
    identity: StoredIdentityCert,
    onSharePublicCer: () -> Unit,
    onExportP12: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    val expireStr = remember(identity.notAfterMillis) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(identity.notAfterMillis))
    }

    ExpressiveGroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.iconCircleBg)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = identity.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "RSA-${identity.keyBitLength} · 有效期至 $expireStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除",
                        tint = cs.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (identity.autoUnlockEnabled) palette.successBg else palette.warningBg
                ) {
                    Text(
                        text = if (identity.autoUnlockEnabled) "本机免口令自动匹配 ✓" else "解密需输私钥密码",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (identity.autoUnlockEnabled) palette.successFg else palette.warningFg,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "指纹 ${identity.sha256Fingerprint.take(17)}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onSharePublicCer,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("发公钥 .cer", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onExportP12,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("导出 .p12", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun RecipientCertCard(
    recipient: StoredRecipientCert,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val palette = LocalSealPalette.current
    val expireStr = remember(recipient.notAfterMillis) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(recipient.notAfterMillis))
    }

    ExpressiveGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.iconCircleBg)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipient.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "RSA-${recipient.keyBitLength} · 有效期至 $expireStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = "SHA-256: ${recipient.sha256Fingerprint.take(23)}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "移除",
                    tint = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyCertCard(title: String, subtitle: String) {
    ExpressiveGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GenerateIdentityDialog(
    onDismiss: () -> Unit,
    onConfirm: (displayName: String, pkcs12Password: String, autoUnlock: Boolean) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var p12Password by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var autoUnlock by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("一键生成个人 X.509 证书") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("证书名称（如你的名字/设备名）") },
                    placeholder = { Text("例如：我的安卓手机") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = p12Password,
                    onValueChange = { p12Password = it },
                    label = { Text("私钥备份保护密码（用于导出 .p12）") },
                    placeholder = { Text("至少 4 位，导入电脑 Acrobat 时使用") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = if (showPwd) MonoCodeStyle else MaterialTheme.typography.bodyLarge,
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(
                                imageVector = if (showPwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("本机免口令自动匹配解锁", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "通过 AndroidKeyStore 托管密码，打开证书加密 PDF 无需再输密码",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoUnlock, onCheckedChange = { autoUnlock = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(displayName.trim(), p12Password, autoUnlock) },
                enabled = displayName.isNotBlank() && p12Password.length >= 4,
                shape = RoundedCornerShape(12.dp)
            ) { Text("立即生成") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ImportP12PasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (label: String, password: String, autoUnlock: Boolean) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var autoUnlock by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("导入 .p12 / .pfx 私钥证书") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("自定义备注名（可选）") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("请输入此 .p12 证书保护密码") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(
                                imageVector = if (showPwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("允许本机免口令自动解密", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "本机硬件 Keystore 托管密码，后续收到证书加密 PDF 直接打开",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoUnlock, onCheckedChange = { autoUnlock = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, password, autoUnlock) },
                shape = RoundedCornerShape(12.dp)
            ) { Text("验证并导入") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
