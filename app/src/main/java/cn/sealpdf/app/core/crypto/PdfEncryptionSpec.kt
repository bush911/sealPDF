package cn.sealpdf.app.core.crypto

import java.io.File
import java.security.cert.X509Certificate

/**
 * Credential mechanism used to lock the document.
 *
 * - [PASSWORD]: Open password (works for both standard PDF and `.sealpdf` exclusive mode).
 * - [CERTIFICATE]: ISO 32000 Public-Key Certificate encryption (PKCS#7 / X.509 `.cer`, Route 1).
 *   Recipients decrypt using their private key (`.p12`) with zero document-password exchange;
 *   interoperable with SealPDF Offline Viewer, Adobe Acrobat Reader, and Foxit PDF.
 */
enum class ProtectionCredentialMode(
    val shortLabel: String,
    val title: String
) {
    PASSWORD("口令加密", "打开口令加密"),
    CERTIFICATE("证书加密", "X.509 公钥证书加密")
}

/**
 * Output format strategy selected by the user when using [ProtectionCredentialMode.PASSWORD].
 */
enum class OutputFormatMode(
    val shortLabel: String,
    val title: String,
    val badge: String,
    val description: String,
    val fileExtension: String,
    val mimeType: String
) {
    STANDARD_PDF(
        shortLabel = "通用加密 PDF",
        title = "标准加密 PDF（苹果免装软件）",
        badge = "兼容 iPhone · 通用",
        description = "输出国际标准加密 .pdf；iPhone 无需安装第三方软件即可在微信或自带「文件 / 图书」输口令阅读。",
        fileExtension = "pdf",
        mimeType = "application/pdf"
    ),
    SEALPDF_EXCLUSIVE(
        shortLabel = "密匣专享格式",
        title = "安卓强制专享密匣 (.sealpdf)",
        badge = "仅限 PDF 密匣 · 防截屏",
        description = "Argon2id + AES-256-GCM 封装；微信、WPS 与第三方 PDF 软件完全无法打开，强制仅限安卓端 PDF 密匣零联网防截屏阅读（⚠️ 苹果手机无法直接打开）。",
        fileExtension = "sealpdf",
        mimeType = "application/octet-stream"
    )
}

/**
 * Standard PDF encryption algorithms supported by SealPDF.
 */
enum class EncryptionAlgorithm(
    val shortLabel: String,
    val displayTitle: String,
    val specBadge: String,
    val description: String,
    val keyLengthBits: Int
) {
    AES_256(
        shortLabel = "AES-256",
        displayTitle = "AES-256 强加密（推荐）",
        specBadge = "ISO 32000-2 · R6",
        description = "抗暴力破解最强；iPhone（iOS 11+）与现代阅读器原生支持",
        keyLengthBits = 256
    ),
    AES_128(
        shortLabel = "AES-128",
        displayTitle = "AES-128 高兼容模式",
        specBadge = "PDF 1.6 · R4",
        description = "对旧设备及部分安卓微信内置查看器兼容性更高，强制 AES 非 RC4",
        keyLengthBits = 128
    )
}

/**
 * Standard PDF viewer permission flags (enforced by compliant readers).
 */
data class DocumentPermissions(
    val allowPrint: Boolean = true,
    val allowCopyContent: Boolean = false,
    val allowModify: Boolean = false,
    val allowAnnotations: Boolean = false
)

/**
 * Optional self-verification handle when the sender also encrypted to one of their own `.p12` identities.
 */
data class SelfVerifyCertificateKey(
    val p12File: File,
    val p12Password: String,
    val alias: String?
)

/**
 * Request configuration for local PDF sanitization and encryption.
 */
data class EncryptRequest(
    val credentialMode: ProtectionCredentialMode = ProtectionCredentialMode.PASSWORD,
    val userPassword: String = "",
    val recipientCertificates: List<X509Certificate> = emptyList(),
    val recipientDisplayNames: List<String> = emptyList(),
    val selfVerifyKey: SelfVerifyCertificateKey? = null,
    val outputMode: OutputFormatMode = OutputFormatMode.STANDARD_PDF,
    val algorithm: EncryptionAlgorithm = EncryptionAlgorithm.AES_256,
    val stripMetadata: Boolean = true,
    val permissions: DocumentPermissions = DocumentPermissions(),
    val obfuscateFilename: Boolean = false,
    val customOutputName: String? = null
)
