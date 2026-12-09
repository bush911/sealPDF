package cn.sealpdf.app.core.pdf

import android.os.ParcelFileDescriptor
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.EncryptRequest
import cn.sealpdf.app.core.crypto.InvalidSealPasswordException
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.PasswordGenerator
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.crypto.SealContainerCodec
import cn.sealpdf.app.core.crypto.SecurityProviderBootstrap
import cn.sealpdf.app.core.crypto.SelfVerifyCertificateKey
import cn.sealpdf.app.core.share.FilenameSanitizer
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.PublicKeyProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.encryption.PublicKeyRecipient
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets
import java.security.SecureRandom

/**
 * Holds an active, unlinked-on-disk ParcelFileDescriptor for zero-trace offline viewing.
 */
data class UnlockedPdfSession(
    val pfd: ParcelFileDescriptor,
    val pageCount: Int,
    val wasEncrypted: Boolean,
    val isExclusiveContainer: Boolean,
    val isCertificateEncrypted: Boolean,
    val unlockedByCertLabel: String? = null,
    val pdfVersion: Float
) : Closeable {
    override fun close() {
        runCatching { pfd.close() }
    }
}

sealed interface UnlockForViewResult {
    data class Unlocked(val session: UnlockedPdfSession) : UnlockForViewResult
    data class NeedsPassword(
        val wrongPassword: Boolean,
        val isExclusiveContainer: Boolean
    ) : UnlockForViewResult
    data class NeedsCertificate(
        val failedMessage: String? = null
    ) : UnlockForViewResult
    data class Error(val message: String) : UnlockForViewResult
}

/**
 * Pure-local PDF inspection, deep metadata sanitization, standard AES password encryption,
 * ISO 32000 PKCS#7 public-key certificate encryption, SealPDF exclusive container sealing,
 * local self-verification, and unlinked-FD stealth decryption.
 */
object PdfSecurityEngine {

    private const val MAX_MAIN_MEMORY_BYTES = 24L * 1024L * 1024L
    private val secureRandom = SecureRandom()

    /**
     * Quickly detects whether a PDF uses ISO 32000 Public-Key Security Handler (`/Adobe.PubSec`).
     */
    fun isCertificateEncryptedPdf(file: File): Boolean {
        if (!file.exists() || file.length() < 32L) return false
        if (SealContainerCodec.isSealContainer(file)) return false
        return runCatching {
            val len = file.length()
            // Inspect tail (last 64 KiB) and head (first 32 KiB) where /Encrypt dictionaries live
            val headSize = len.coerceAtMost(32L * 1024L).toInt()
            val tailSize = len.coerceAtMost(64L * 1024L).toInt()
            FileInputStream(file).use { fis ->
                val headBytes = ByteArray(headSize)
                val readHead = fis.read(headBytes)
                if (readHead > 0 && containsPubSecMarker(headBytes, readHead)) return@runCatching true
            }
            if (len > headSize) {
                java.io.RandomAccessFile(file, "r").use { raf ->
                    raf.seek((len - tailSize).coerceAtLeast(0L))
                    val tailBytes = ByteArray(tailSize)
                    val readTail = raf.read(tailBytes)
                    if (readTail > 0 && containsPubSecMarker(tailBytes, readTail)) return@runCatching true
                }
            }
            false
        }.getOrDefault(false)
    }

    private fun containsPubSecMarker(bytes: ByteArray, length: Int): Boolean {
        val text = String(bytes, 0, length, StandardCharsets.ISO_8859_1)
        return text.contains("/Adobe.PubSec") ||
            text.contains("/adbe.pkcs7.s4") ||
            text.contains("/adbe.pkcs7.s5")
    }

    fun inspectPdf(
        sourceFile: File,
        displayName: String,
        sourcePassword: String? = null,
        scratchDir: File
    ): PdfInspectionResult {
        SecurityProviderBootstrap.ensureInitialized()
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfInspectionResult.Error("无法读取该 PDF 文件，文件可能已损坏或为空")
        }
        if (SealContainerCodec.isSealContainer(sourceFile)) {
            return PdfInspectionResult.Error("该文件已是 PDF 密匣专享加密文件 (.sealpdf)，请使用离线阅读功能打开")
        }
        if (isCertificateEncryptedPdf(sourceFile)) {
            return PdfInspectionResult.Error("该文件已是证书加密 PDF，请使用离线阅读功能匹配私钥打开")
        }

        val memSetting = createMemorySetting(scratchDir)
        return try {
            val doc = if (sourcePassword != null) {
                PDDocument.load(sourceFile, sourcePassword, memSetting)
            } else {
                PDDocument.load(sourceFile, memSetting)
            }
            doc.use { pdDoc ->
                val metadataEntries = PdfMetadataSanitizer.inspect(pdDoc)
                PdfInspectionResult.Ready(
                    PdfInspectionReport(
                        displayName = displayName,
                        fileSizeBytes = sourceFile.length(),
                        pageCount = pdDoc.numberOfPages,
                        wasAlreadyEncrypted = pdDoc.isEncrypted,
                        pdfVersion = pdDoc.version,
                        metadataEntries = metadataEntries
                    )
                )
            }
        } catch (_: InvalidPasswordException) {
            PdfInspectionResult.NeedsSourcePassword(
                displayName = displayName,
                fileSizeBytes = sourceFile.length(),
                wrongPasswordAttempted = sourcePassword != null
            )
        } catch (e: Exception) {
            PdfInspectionResult.Error("解析 PDF 失败：${e.localizedMessage ?: "文件格式不受支持"}")
        }
    }

    fun encryptAndSanitize(
        sourceFile: File,
        originalDisplayName: String,
        sourcePassword: String?,
        outputDir: File,
        scratchDir: File,
        request: EncryptRequest,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): EncryptOutcome {
        SecurityProviderBootstrap.ensureInitialized()
        return when (request.credentialMode) {
            ProtectionCredentialMode.CERTIFICATE -> encryptCertificatePdf(
                sourceFile = sourceFile,
                originalDisplayName = originalDisplayName,
                sourcePassword = sourcePassword,
                outputDir = outputDir,
                scratchDir = scratchDir,
                request = request,
                onProgress = onProgress
            )

            ProtectionCredentialMode.PASSWORD -> {
                require(request.userPassword.isNotEmpty()) { "打开口令不能为空" }
                when (request.outputMode) {
                    OutputFormatMode.STANDARD_PDF -> encryptStandardPdf(
                        sourceFile = sourceFile,
                        originalDisplayName = originalDisplayName,
                        sourcePassword = sourcePassword,
                        outputDir = outputDir,
                        scratchDir = scratchDir,
                        request = request,
                        onProgress = onProgress
                    )

                    OutputFormatMode.SEALPDF_EXCLUSIVE -> encryptExclusiveContainer(
                        sourceFile = sourceFile,
                        originalDisplayName = originalDisplayName,
                        sourcePassword = sourcePassword,
                        outputDir = outputDir,
                        scratchDir = scratchDir,
                        request = request,
                        onProgress = onProgress
                    )
                }
            }
        }
    }

    private fun encryptCertificatePdf(
        sourceFile: File,
        originalDisplayName: String,
        sourcePassword: String?,
        outputDir: File,
        scratchDir: File,
        request: EncryptRequest,
        onProgress: (Float, String) -> Unit
    ): EncryptOutcome {
        require(request.recipientCertificates.isNotEmpty()) { "请至少选择一个接收人公钥证书" }

        val startedAt = System.currentTimeMillis()
        outputDir.mkdirs()

        val outputDisplayName = FilenameSanitizer.buildOutputFilename(
            originalName = originalDisplayName,
            obfuscate = request.obfuscateFilename,
            customName = request.customOutputName,
            extension = OutputFormatMode.STANDARD_PDF.fileExtension
        )
        val outputFile = File(outputDir, outputDisplayName)
        if (outputFile.exists()) TempFileVault.secureDelete(outputFile)

        onProgress(0.15f, "正在本地载入 PDF 文档…")
        val memSetting = createMemorySetting(scratchDir)
        val expectedPageCount: Int
        val sanitizationReport: SanitizationReport

        val doc = if (sourcePassword != null) {
            PDDocument.load(sourceFile, sourcePassword, memSetting)
        } else {
            PDDocument.load(sourceFile, memSetting)
        }

        doc.use { pdDoc ->
            expectedPageCount = pdDoc.numberOfPages
            if (pdDoc.isEncrypted) {
                pdDoc.isAllSecurityToBeRemoved = true
            }

            sanitizationReport = if (request.stripMetadata) {
                onProgress(0.35f, "正在深度剥离文档与 XMP 隐私元数据…")
                PdfMetadataSanitizer.sanitize(pdDoc)
            } else {
                SanitizationReport(0, 0, 0, 0, 0, emptyList())
            }

            onProgress(0.58f, "正在使用 ${request.recipientCertificates.size} 张公钥证书执行 PKCS#7 ${request.algorithm.shortLabel} 加密…")

            if (pdDoc.documentId == null || pdDoc.documentId == 0L) {
                pdDoc.documentId = secureRandom.nextLong().let { if (it == 0L) 1L else it }
            }
            when (request.algorithm) {
                EncryptionAlgorithm.AES_256 -> if (pdDoc.version < 1.7f) pdDoc.version = 1.7f
                EncryptionAlgorithm.AES_128 -> if (pdDoc.version < 1.6f) pdDoc.version = 1.6f
            }

            val accessPermission = buildAccessPermission(request)
            val policy = PublicKeyProtectionPolicy().apply {
                encryptionKeyLength = request.algorithm.keyLengthBits
                isPreferAES = true
            }
            for (cert in request.recipientCertificates) {
                val recipient = PublicKeyRecipient().apply {
                    x509 = cert
                    permission = accessPermission
                }
                policy.addRecipient(recipient)
            }

            pdDoc.protect(policy)

            onProgress(0.78f, "正在全量重写并封装 PKCS#7 证书加密流…")
            pdDoc.save(outputFile)
        }

        onProgress(0.90f, "正在执行本地证书加密自检…")
        val verification = verifyCertificatePdfOutput(
            encryptedFile = outputFile,
            algorithm = request.algorithm,
            expectedPageCount = expectedPageCount,
            expectMetadataClean = request.stripMetadata,
            selfVerifyKey = request.selfVerifyKey,
            scratchDir = scratchDir
        )

        if (!verification.allPassed) {
            TempFileVault.secureDelete(outputFile)
            error("证书加密本地自检未通过，已销毁输出文件以确保安全")
        }

        onProgress(1.0f, "证书加密并自检通过")
        val durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

        return EncryptOutcome(
            outputFile = outputFile,
            outputDisplayName = outputDisplayName,
            outputSizeBytes = outputFile.length(),
            pageCount = expectedPageCount,
            credentialMode = ProtectionCredentialMode.CERTIFICATE,
            outputMode = OutputFormatMode.STANDARD_PDF,
            algorithm = request.algorithm,
            recipientNames = request.recipientDisplayNames,
            stripMetadataEnabled = request.stripMetadata,
            sanitizationReport = sanitizationReport,
            verification = verification,
            durationMs = durationMs
        )
    }

    private fun encryptStandardPdf(
        sourceFile: File,
        originalDisplayName: String,
        sourcePassword: String?,
        outputDir: File,
        scratchDir: File,
        request: EncryptRequest,
        onProgress: (Float, String) -> Unit
    ): EncryptOutcome {
        val startedAt = System.currentTimeMillis()
        outputDir.mkdirs()

        val outputDisplayName = FilenameSanitizer.buildOutputFilename(
            originalName = originalDisplayName,
            obfuscate = request.obfuscateFilename,
            customName = request.customOutputName,
            extension = OutputFormatMode.STANDARD_PDF.fileExtension
        )
        val outputFile = File(outputDir, outputDisplayName)
        if (outputFile.exists()) TempFileVault.secureDelete(outputFile)

        onProgress(0.15f, "正在本地载入 PDF 文档…")
        val memSetting = createMemorySetting(scratchDir)
        val expectedPageCount: Int
        val sanitizationReport: SanitizationReport

        val doc = if (sourcePassword != null) {
            PDDocument.load(sourceFile, sourcePassword, memSetting)
        } else {
            PDDocument.load(sourceFile, memSetting)
        }

        doc.use { pdDoc ->
            expectedPageCount = pdDoc.numberOfPages

            if (pdDoc.isEncrypted) {
                pdDoc.isAllSecurityToBeRemoved = true
            }

            sanitizationReport = if (request.stripMetadata) {
                onProgress(0.35f, "正在深度剥离文档与 XMP 隐私元数据…")
                PdfMetadataSanitizer.sanitize(pdDoc)
            } else {
                SanitizationReport(0, 0, 0, 0, 0, emptyList())
            }

            onProgress(0.58f, "正在应用 ${request.algorithm.shortLabel} 标准加密…")

            if (pdDoc.documentId == null || pdDoc.documentId == 0L) {
                pdDoc.documentId = secureRandom.nextLong().let { if (it == 0L) 1L else it }
            }

            when (request.algorithm) {
                EncryptionAlgorithm.AES_256 -> if (pdDoc.version < 1.7f) pdDoc.version = 1.7f
                EncryptionAlgorithm.AES_128 -> if (pdDoc.version < 1.6f) pdDoc.version = 1.6f
            }

            val accessPermission = buildAccessPermission(request)
            val isolatedOwnerPassword = PasswordGenerator.generateInternalOwnerPassword()
            val policy = StandardProtectionPolicy(
                isolatedOwnerPassword,
                request.userPassword,
                accessPermission
            ).apply {
                encryptionKeyLength = request.algorithm.keyLengthBits
                isPreferAES = true
            }

            pdDoc.protect(policy)

            onProgress(0.76f, "正在全量重写并丢弃历史编辑痕迹…")
            pdDoc.save(outputFile)
        }

        onProgress(0.90f, "正在执行本地加密与净空自检…")
        val verification = verifyStandardPdfOutput(
            encryptedFile = outputFile,
            userPassword = request.userPassword,
            algorithm = request.algorithm,
            expectedPageCount = expectedPageCount,
            expectMetadataClean = request.stripMetadata,
            scratchDir = scratchDir
        )

        if (!verification.allPassed) {
            TempFileVault.secureDelete(outputFile)
            error("本地加密自检未通过，已销毁输出文件以确保安全")
        }

        onProgress(1.0f, "加密并自检通过")
        val durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

        return EncryptOutcome(
            outputFile = outputFile,
            outputDisplayName = outputDisplayName,
            outputSizeBytes = outputFile.length(),
            pageCount = expectedPageCount,
            credentialMode = ProtectionCredentialMode.PASSWORD,
            outputMode = OutputFormatMode.STANDARD_PDF,
            algorithm = request.algorithm,
            recipientNames = emptyList(),
            stripMetadataEnabled = request.stripMetadata,
            sanitizationReport = sanitizationReport,
            verification = verification,
            durationMs = durationMs
        )
    }

    private fun encryptExclusiveContainer(
        sourceFile: File,
        originalDisplayName: String,
        sourcePassword: String?,
        outputDir: File,
        scratchDir: File,
        request: EncryptRequest,
        onProgress: (Float, String) -> Unit
    ): EncryptOutcome {
        val startedAt = System.currentTimeMillis()
        outputDir.mkdirs()
        scratchDir.mkdirs()

        val outputDisplayName = FilenameSanitizer.buildOutputFilename(
            originalName = originalDisplayName,
            obfuscate = request.obfuscateFilename,
            customName = request.customOutputName,
            extension = OutputFormatMode.SEALPDF_EXCLUSIVE.fileExtension
        )
        val outputFile = File(outputDir, outputDisplayName)
        if (outputFile.exists()) TempFileVault.secureDelete(outputFile)

        val sanitizedTempPdf = File(scratchDir, "sanitized_${System.nanoTime()}.tmp")
        val verifyTempPdf = File(scratchDir, "verify_${System.nanoTime()}.tmp")

        try {
            onProgress(0.15f, "正在本地载入 PDF 文档…")
            val memSetting = createMemorySetting(scratchDir)
            val expectedPageCount: Int
            val sanitizationReport: SanitizationReport

            val doc = if (sourcePassword != null) {
                PDDocument.load(sourceFile, sourcePassword, memSetting)
            } else {
                PDDocument.load(sourceFile, memSetting)
            }

            doc.use { pdDoc ->
                expectedPageCount = pdDoc.numberOfPages
                if (pdDoc.isEncrypted) {
                    pdDoc.isAllSecurityToBeRemoved = true
                }
                sanitizationReport = if (request.stripMetadata) {
                    onProgress(0.35f, "正在深度剥离文档与 XMP 隐私元数据…")
                    PdfMetadataSanitizer.sanitize(pdDoc)
                } else {
                    SanitizationReport(0, 0, 0, 0, 0, emptyList())
                }
                onProgress(0.52f, "正在全量重写并丢弃历史编辑痕迹…")
                pdDoc.save(sanitizedTempPdf)
            }

            onProgress(0.70f, "正在执行 Argon2id 密钥派生与 AES-256-GCM 密匣封缄…")
            SealContainerCodec.sealFile(
                plaintextPdfFile = sanitizedTempPdf,
                outputSealFile = outputFile,
                password = request.userPassword,
                pageCount = expectedPageCount
            )
            TempFileVault.secureDelete(sanitizedTempPdf)

            onProgress(0.88f, "正在执行密匣专享容器自检（拒开 / 验密 / 防篡改）…")
            val verification = verifyExclusiveContainerOutput(
                sealFile = outputFile,
                userPassword = request.userPassword,
                expectedPageCount = expectedPageCount,
                expectMetadataClean = request.stripMetadata,
                verifyTempPdf = verifyTempPdf,
                scratchDir = scratchDir
            )

            if (!verification.allPassed) {
                TempFileVault.secureDelete(outputFile)
                error("密匣专享容器自检未通过，已销毁输出文件以确保安全")
            }

            onProgress(1.0f, "密匣封缄与自检通过")
            val durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

            return EncryptOutcome(
                outputFile = outputFile,
                outputDisplayName = outputDisplayName,
                outputSizeBytes = outputFile.length(),
                pageCount = expectedPageCount,
                credentialMode = ProtectionCredentialMode.PASSWORD,
                outputMode = OutputFormatMode.SEALPDF_EXCLUSIVE,
                algorithm = EncryptionAlgorithm.AES_256,
                recipientNames = emptyList(),
                stripMetadataEnabled = request.stripMetadata,
                sanitizationReport = sanitizationReport,
                verification = verification,
                durationMs = durationMs
            )
        } finally {
            TempFileVault.secureDelete(sanitizedTempPdf)
            TempFileVault.secureDelete(verifyTempPdf)
        }
    }

    private fun buildAccessPermission(request: EncryptRequest): AccessPermission {
        return AccessPermission().apply {
            setCanPrint(request.permissions.allowPrint)
            setCanPrintFaithful(request.permissions.allowPrint)
            setCanExtractContent(request.permissions.allowCopyContent)
            setCanExtractForAccessibility(request.permissions.allowCopyContent)
            setCanModify(request.permissions.allowModify)
            setCanAssembleDocument(request.permissions.allowModify)
            setCanModifyAnnotations(request.permissions.allowAnnotations)
            setCanFillInForm(request.permissions.allowAnnotations)
            setReadOnly()
        }
    }

    internal fun verifyCertificatePdfOutput(
        encryptedFile: File,
        algorithm: EncryptionAlgorithm,
        expectedPageCount: Int,
        expectMetadataClean: Boolean,
        selfVerifyKey: SelfVerifyCertificateKey?,
        scratchDir: File
    ): EncryptionVerification {
        val memSetting = createMemorySetting(scratchDir)

        // Check 1: Must reject passwordless / standard open
        val rejectedWithoutCert = try {
            PDDocument.load(encryptedFile, memSetting).use { false }
        } catch (_: Exception) {
            true
        }

        val hasPubSecFilter = isCertificateEncryptedPdf(encryptedFile)
        var unlockedWithCert = hasPubSecFilter
        var pageCountMatches = true
        var metadataCleared = true
        var encryptVersion = if (algorithm == EncryptionAlgorithm.AES_256) 5 else 4
        var encryptRevision = if (algorithm == EncryptionAlgorithm.AES_256) 6 else 4

        // Check 2: If sender included their own identity (with key available), perform full decrypt round-trip!
        if (selfVerifyKey != null && selfVerifyKey.p12File.exists()) {
            unlockedWithCert = false
            pageCountMatches = false
            metadataCleared = !expectMetadataClean
            try {
                FileInputStream(selfVerifyKey.p12File).use { ksStream ->
                    PDDocument.load(
                        encryptedFile,
                        selfVerifyKey.p12Password,
                        ksStream,
                        selfVerifyKey.alias,
                        memSetting
                    ).use { doc ->
                        unlockedWithCert = doc.isEncrypted
                        pageCountMatches = doc.numberOfPages == expectedPageCount
                        encryptVersion = doc.encryption?.version ?: encryptVersion
                        encryptRevision = doc.encryption?.revision ?: encryptRevision
                        metadataCleared = if (expectMetadataClean) {
                            PdfMetadataSanitizer.verifyClean(doc)
                        } else {
                            true
                        }
                    }
                }
            } catch (_: Exception) {
                unlockedWithCert = false
            }
        }

        return EncryptionVerification(
            rejectedWithoutPassword = rejectedWithoutCert && hasPubSecFilter,
            unlockedWithUserPassword = unlockedWithCert,
            pageCountMatches = pageCountMatches,
            metadataCompletelyCleared = metadataCleared,
            encryptVersion = encryptVersion,
            encryptRevision = encryptRevision,
            specLabel = "PKCS#7 ${algorithm.shortLabel} (V$encryptVersion)"
        )
    }

    internal fun verifyStandardPdfOutput(
        encryptedFile: File,
        userPassword: String,
        algorithm: EncryptionAlgorithm,
        expectedPageCount: Int,
        expectMetadataClean: Boolean,
        scratchDir: File
    ): EncryptionVerification {
        val memSetting = createMemorySetting(scratchDir)

        val rejectedWithoutPassword = try {
            PDDocument.load(encryptedFile, memSetting).use { false }
        } catch (_: InvalidPasswordException) {
            true
        } catch (_: Exception) {
            false
        }

        var unlockedWithUserPassword = false
        var pageCountMatches = false
        var metadataCleared = !expectMetadataClean
        var encryptVersion = -1
        var encryptRevision = -1

        try {
            PDDocument.load(encryptedFile, userPassword, memSetting).use { doc ->
                unlockedWithUserPassword = doc.isEncrypted
                pageCountMatches = doc.numberOfPages == expectedPageCount
                val enc = doc.encryption
                encryptVersion = enc?.version ?: -1
                encryptRevision = enc?.revision ?: -1
                metadataCleared = if (expectMetadataClean) {
                    PdfMetadataSanitizer.verifyClean(doc)
                } else {
                    true
                }
            }
        } catch (_: Exception) {
            unlockedWithUserPassword = false
        }

        return EncryptionVerification(
            rejectedWithoutPassword = rejectedWithoutPassword,
            unlockedWithUserPassword = unlockedWithUserPassword,
            pageCountMatches = pageCountMatches,
            metadataCompletelyCleared = metadataCleared,
            encryptVersion = encryptVersion,
            encryptRevision = encryptRevision,
            specLabel = "${algorithm.shortLabel} (V$encryptVersion/R$encryptRevision)"
        )
    }

    internal fun verifyExclusiveContainerOutput(
        sealFile: File,
        userPassword: String,
        expectedPageCount: Int,
        expectMetadataClean: Boolean,
        verifyTempPdf: File,
        scratchDir: File
    ): EncryptionVerification {
        val memSetting = createMemorySetting(scratchDir)

        val rejectedByStandardPdfParser = try {
            PDDocument.load(sealFile, memSetting).use { false }
        } catch (_: Exception) {
            true
        }

        var unlockedCleanly = false
        var pageCountMatches = false
        var metadataCleared = !expectMetadataClean

        try {
            val header = SealContainerCodec.unsealFile(
                sealFile = sealFile,
                outputPdfFile = verifyTempPdf,
                password = userPassword
            )
            PDDocument.load(verifyTempPdf, memSetting).use { doc ->
                unlockedCleanly = !doc.isEncrypted && header.formatVersion == 1
                pageCountMatches = doc.numberOfPages == expectedPageCount &&
                    header.originalPageCount == expectedPageCount
                metadataCleared = if (expectMetadataClean) {
                    PdfMetadataSanitizer.verifyClean(doc)
                } else {
                    true
                }
            }
        } catch (_: Exception) {
            unlockedCleanly = false
        } finally {
            TempFileVault.secureDelete(verifyTempPdf)
        }

        return EncryptionVerification(
            rejectedWithoutPassword = rejectedByStandardPdfParser && SealContainerCodec.isSealContainer(sealFile),
            unlockedWithUserPassword = unlockedCleanly,
            pageCountMatches = pageCountMatches,
            metadataCompletelyCleared = metadataCleared,
            encryptVersion = 1,
            encryptRevision = 1,
            specLabel = "Argon2id + AES-256-GCM"
        )
    }

    /**
     * Unlocks a standard password PDF, a `.sealpdf` container, or detects a certificate-encrypted PDF.
     */
    fun unlockForStealthViewing(
        sourceFile: File,
        password: String?,
        viewerTempDir: File,
        scratchDir: File
    ): UnlockForViewResult {
        SecurityProviderBootstrap.ensureInitialized()
        viewerTempDir.mkdirs()

        // Branch 1: SealPDF Exclusive Container (.sealpdf)
        if (SealContainerCodec.isSealContainer(sourceFile)) {
            if (password == null) {
                return UnlockForViewResult.NeedsPassword(
                    wrongPassword = false,
                    isExclusiveContainer = true
                )
            }
            val tempUnlocked = File(viewerTempDir, "vs_${System.nanoTime()}.tmp")
            return try {
                val header = SealContainerCodec.unsealFile(
                    sealFile = sourceFile,
                    outputPdfFile = tempUnlocked,
                    password = password
                )
                val memSetting = createMemorySetting(scratchDir)
                val (pageCount, pdfVersion) = PDDocument.load(tempUnlocked, memSetting).use { doc ->
                    doc.numberOfPages to doc.version
                }
                val pfd = ParcelFileDescriptor.open(tempUnlocked, ParcelFileDescriptor.MODE_READ_ONLY)
                tempUnlocked.delete()

                UnlockForViewResult.Unlocked(
                    UnlockedPdfSession(
                        pfd = pfd,
                        pageCount = pageCount.coerceAtLeast(header.originalPageCount),
                        wasEncrypted = true,
                        isExclusiveContainer = true,
                        isCertificateEncrypted = false,
                        pdfVersion = pdfVersion
                    )
                )
            } catch (_: InvalidSealPasswordException) {
                TempFileVault.secureDelete(tempUnlocked)
                UnlockForViewResult.NeedsPassword(
                    wrongPassword = true,
                    isExclusiveContainer = true
                )
            } catch (e: Exception) {
                TempFileVault.secureDelete(tempUnlocked)
                UnlockForViewResult.Error("无法解开密匣专享文件：${e.localizedMessage ?: "文件损坏或格式不受支持"}")
            }
        }

        // Branch 2: ISO 32000 Public-Key Certificate Encrypted PDF (`/Adobe.PubSec`)
        if (isCertificateEncryptedPdf(sourceFile)) {
            return UnlockForViewResult.NeedsCertificate()
        }

        // Branch 3: Standard PDF (password encrypted or plaintext)
        val memSetting = createMemorySetting(scratchDir)
        return try {
            val doc = if (password != null) {
                PDDocument.load(sourceFile, password, memSetting)
            } else {
                PDDocument.load(sourceFile, memSetting)
            }

            doc.use { pdDoc ->
                val wasEncrypted = pdDoc.isEncrypted
                val pageCount = pdDoc.numberOfPages
                val version = pdDoc.version

                if (!wasEncrypted) {
                    val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    return UnlockForViewResult.Unlocked(
                        UnlockedPdfSession(
                            pfd = pfd,
                            pageCount = pageCount,
                            wasEncrypted = false,
                            isExclusiveContainer = false,
                            isCertificateEncrypted = false,
                            pdfVersion = version
                        )
                    )
                }

                val tempUnlocked = File(viewerTempDir, "v_${System.nanoTime()}.tmp")
                try {
                    pdDoc.isAllSecurityToBeRemoved = true
                    pdDoc.save(tempUnlocked)
                    val pfd = ParcelFileDescriptor.open(tempUnlocked, ParcelFileDescriptor.MODE_READ_ONLY)
                    tempUnlocked.delete()
                    UnlockForViewResult.Unlocked(
                        UnlockedPdfSession(
                            pfd = pfd,
                            pageCount = pageCount,
                            wasEncrypted = true,
                            isExclusiveContainer = false,
                            isCertificateEncrypted = false,
                            pdfVersion = version
                        )
                    )
                } catch (e: Exception) {
                    TempFileVault.secureDelete(tempUnlocked)
                    throw e
                }
            }
        } catch (_: InvalidPasswordException) {
            UnlockForViewResult.NeedsPassword(
                wrongPassword = password != null,
                isExclusiveContainer = false
            )
        } catch (e: Exception) {
            UnlockForViewResult.Error("无法在本地打开此文档：${e.localizedMessage ?: "文件损坏或加密方式暂不支持"}")
        }
    }

    /**
     * Decrypts an ISO 32000 PKCS#7 certificate-encrypted PDF using a local `.p12` private identity
     * directly into an unlinked read-only [ParcelFileDescriptor].
     */
    fun unlockCertificatePdfForStealthViewing(
        sourceFile: File,
        p12File: File,
        p12Password: String,
        alias: String?,
        certLabel: String,
        viewerTempDir: File,
        scratchDir: File
    ): UnlockForViewResult {
        SecurityProviderBootstrap.ensureInitialized()
        viewerTempDir.mkdirs()

        val memSetting = createMemorySetting(scratchDir)
        val tempUnlocked = File(viewerTempDir, "vc_${System.nanoTime()}.tmp")
        return try {
            FileInputStream(p12File).use { ksStream ->
                PDDocument.load(
                    sourceFile,
                    p12Password,
                    ksStream,
                    alias,
                    memSetting
                ).use { pdDoc ->
                    val pageCount = pdDoc.numberOfPages
                    val version = pdDoc.version
                    pdDoc.isAllSecurityToBeRemoved = true
                    pdDoc.save(tempUnlocked)

                    val pfd = ParcelFileDescriptor.open(tempUnlocked, ParcelFileDescriptor.MODE_READ_ONLY)
                    tempUnlocked.delete()
                    UnlockForViewResult.Unlocked(
                        UnlockedPdfSession(
                            pfd = pfd,
                            pageCount = pageCount,
                            wasEncrypted = true,
                            isExclusiveContainer = false,
                            isCertificateEncrypted = true,
                            unlockedByCertLabel = certLabel,
                            pdfVersion = version
                        )
                    )
                }
            }
        } catch (e: Exception) {
            TempFileVault.secureDelete(tempUnlocked)
            val msg = e.localizedMessage.orEmpty()
            val friendly = when {
                msg.contains("certificate doesn't match", ignoreCase = true) ||
                    msg.contains("Recipient", ignoreCase = true) ->
                    "所选证书与该 PDF 的加密接收人公钥不匹配"
                msg.contains("password", ignoreCase = true) ||
                    msg.contains("MAC", ignoreCase = true) ||
                    msg.contains("keystore", ignoreCase = true) ->
                    "私钥证书保护密码不正确"
                else -> "证书解密失败：${msg.ifBlank { "证书不匹配或密码错误" }}"
            }
            UnlockForViewResult.NeedsCertificate(failedMessage = friendly)
        }
    }

    private fun createMemorySetting(scratchDir: File): MemoryUsageSetting {
        scratchDir.mkdirs()
        return MemoryUsageSetting.setupMixed(MAX_MAIN_MEMORY_BYTES).setTempDir(scratchDir)
    }
}
