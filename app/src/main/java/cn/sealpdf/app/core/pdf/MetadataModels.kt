package cn.sealpdf.app.core.pdf

import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import java.io.File

enum class MetadataCategory(val label: String) {
    DOC_INFO("文档属性 (/Info)"),
    CUSTOM_INFO("自定义字段"),
    XMP_CATALOG("文档级 XMP 流"),
    XMP_PAGE("页面级 XMP 流"),
    XMP_XOBJECT("内嵌图片/对象元数据"),
    PIECE_INFO("软件私有工程数据"),
    THUMBNAIL("旧版页面缩略图")
}

data class MetadataEntry(
    val category: MetadataCategory,
    val key: String,
    val valuePreview: String
)

data class PdfInspectionReport(
    val displayName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val wasAlreadyEncrypted: Boolean,
    val pdfVersion: Float,
    val metadataEntries: List<MetadataEntry>
) {
    val hasSensitiveMetadata: Boolean get() = metadataEntries.isNotEmpty()
}

sealed interface PdfInspectionResult {
    data class Ready(val report: PdfInspectionReport) : PdfInspectionResult
    data class NeedsSourcePassword(
        val displayName: String,
        val fileSizeBytes: Long,
        val wrongPasswordAttempted: Boolean = false
    ) : PdfInspectionResult
    data class Error(val message: String) : PdfInspectionResult
}

data class SanitizationReport(
    val removedInfoFields: Int,
    val removedXmpStreams: Int,
    val removedPieceInfoCount: Int,
    val removedThumbnails: Int,
    val removedObjectMetadataCount: Int,
    val removedKeysPreview: List<String>
) {
    val totalRemovedItems: Int
        get() = removedInfoFields +
            removedXmpStreams +
            removedPieceInfoCount +
            removedThumbnails +
            removedObjectMetadataCount
}

data class EncryptionVerification(
    val rejectedWithoutPassword: Boolean,
    val unlockedWithUserPassword: Boolean,
    val pageCountMatches: Boolean,
    val metadataCompletelyCleared: Boolean,
    val encryptVersion: Int,
    val encryptRevision: Int,
    val specLabel: String
) {
    val allPassed: Boolean
        get() = rejectedWithoutPassword &&
            unlockedWithUserPassword &&
            pageCountMatches &&
            metadataCompletelyCleared
}

data class EncryptOutcome(
    val outputFile: File,
    val outputDisplayName: String,
    val outputSizeBytes: Long,
    val pageCount: Int,
    val credentialMode: ProtectionCredentialMode,
    val outputMode: OutputFormatMode,
    val algorithm: EncryptionAlgorithm,
    val recipientNames: List<String>,
    val stripMetadataEnabled: Boolean,
    val sanitizationReport: SanitizationReport,
    val verification: EncryptionVerification,
    val durationMs: Long
)
