package cn.sealpdf.app.core.pdf

import cn.sealpdf.app.core.crypto.DocumentPermissions
import cn.sealpdf.app.core.crypto.EncryptRequest
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.SealContainerCodec
import cn.sealpdf.app.core.crypto.SecurityProviderBootstrap
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDMetadata
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Calendar

class PdfEncryptionAndSanitizationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setUp() {
        SecurityProviderBootstrap.ensureInitialized()
    }

    private fun createMetadataRichSamplePdf(name: String = "secret_report.pdf"): File {
        val file = tempFolder.newFile(name)
        PDDocument().use { doc ->
            val page1 = PDPage()
            val page2 = PDPage()

            // Attach page-level PieceInfo & Metadata
            page1.cosObject.setItem(COSName.getPDFName("PieceInfo"), COSDictionary().apply {
                setString("PrivateApp", "SecretEditorV9")
            })
            val pageXmp = PDMetadata(doc)
            pageXmp.importXMPMetadata("<x:xmpmeta>PageSecretTrace</x:xmpmeta>".toByteArray(StandardCharsets.UTF_8))
            page1.metadata = pageXmp

            doc.addPage(page1)
            doc.addPage(page2)

            // Attach /Info standard + custom metadata
            val info = PDDocumentInformation().apply {
                title = "Confidential Medical Report"
                author = "Zhang San Sensitive Author"
                subject = "Internal Review"
                keywords = "Private,Hospital"
                creator = "Microsoft Word 2026"
                producer = "macOS Quartz PDFContext"
                creationDate = Calendar.getInstance()
                modificationDate = Calendar.getInstance()
                setCustomMetadataValue("EmployeeID", "EMP-998877")
            }
            doc.documentInformation = info

            // Attach Catalog XMP stream & PieceInfo
            val xmpXml = """
                <?xpacket begin="" id="W5M0MpCehiHzreSzNTczkc9d"?>
                <x:xmpmeta xmlns:x="adobe:ns:meta/">
                  <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
                    <rdf:Description xmlns:dc="http://purl.org/dc/elements/1.1/"
                                     xmlns:xmp="http://ns.adobe.com/xap/1.0/"
                                     xmlns:pdf="http://ns.adobe.com/pdf/1.3/"
                                     xmlns:xmpMM="http://ns.adobe.com/xap/1.0/mm/">
                      <dc:creator>Zhang San XMP Creator</dc:creator>
                      <xmp:CreatorTool>WPS Office Pro</xmp:CreatorTool>
                      <pdf:Producer>WPS Engine</pdf:Producer>
                      <xmpMM:DocumentID>uuid:1234-secret-uuid</xmpMM:DocumentID>
                    </rdf:Description>
                  </rdf:RDF>
                </x:xmpmeta>
                <?xpacket end="w"?>
            """.trimIndent()
            val catalogXmp = PDMetadata(doc, ByteArrayInputStream(xmpXml.toByteArray(StandardCharsets.UTF_8)))
            doc.documentCatalog.metadata = catalogXmp
            doc.documentCatalog.cosObject.setItem(COSName.getPDFName("PieceInfo"), COSDictionary().apply {
                setString("Illustrator", "PrivateLayerData")
            })

            doc.save(file)
        }
        return file
    }

    @Test
    fun inspectDetectsInfoCustomXmpAndPieceInfo() {
        val sample = createMetadataRichSamplePdf()
        val scratch = tempFolder.newFolder("scratch_inspect")

        val result = PdfSecurityEngine.inspectPdf(sample, "secret_report.pdf", null, scratch)
        assertTrue(result is PdfInspectionResult.Ready)
        val report = (result as PdfInspectionResult.Ready).report

        assertEquals(2, report.pageCount)
        assertFalse(report.wasAlreadyEncrypted)
        assertTrue(report.hasSensitiveMetadata)
        assertTrue(report.metadataEntries.any { it.category == MetadataCategory.DOC_INFO })
        assertTrue(report.metadataEntries.any { it.category == MetadataCategory.CUSTOM_INFO && it.key == "EmployeeID" })
        assertTrue(report.metadataEntries.any { it.category == MetadataCategory.XMP_CATALOG })
        assertTrue(report.metadataEntries.any { it.category == MetadataCategory.XMP_PAGE })
        assertTrue(report.metadataEntries.any { it.category == MetadataCategory.PIECE_INFO })
    }

    @Test
    fun aes256EncryptionStripsAllMetadataAndPassesSelfVerification() {
        val sample = createMetadataRichSamplePdf("aes256_src.pdf")
        val outDir = tempFolder.newFolder("out_256")
        val scratch = tempFolder.newFolder("scratch_256")
        val userPwd = "K7mP-4xNq-9vRt"

        val outcome = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sample,
            originalDisplayName = "张三报告.pdf",
            sourcePassword = null,
            outputDir = outDir,
            scratchDir = scratch,
            request = EncryptRequest(
                userPassword = userPwd,
                algorithm = EncryptionAlgorithm.AES_256,
                stripMetadata = true,
                permissions = DocumentPermissions(allowPrint = true, allowCopyContent = false),
                obfuscateFilename = true
            )
        )

        assertTrue(outcome.outputFile.exists())
        assertTrue(outcome.verification.allPassed)
        assertEquals(5, outcome.verification.encryptVersion)
        assertEquals(6, outcome.verification.encryptRevision)
        assertEquals(2, outcome.pageCount)
        assertTrue(outcome.sanitizationReport.totalRemovedItems >= 10)
        assertFalse(outcome.outputDisplayName.contains("张三"))

        // Verify raw ciphertext bytes do NOT leak any original metadata strings
        val rawText = String(outcome.outputFile.readBytes(), StandardCharsets.ISO_8859_1)
        assertFalse(rawText.contains("Zhang San"))
        assertFalse(rawText.contains("EMP-998877"))
        assertFalse(rawText.contains("WPS Office Pro"))
        assertFalse(rawText.contains("SecretEditorV9"))

        // Verify wrong password is rejected
        try {
            PDDocument.load(outcome.outputFile, "wrong-password").use {
                fail("Wrong password must fail")
            }
        } catch (_: InvalidPasswordException) {
            // Expected
        }

        // Verify valid password opens cleanly with clean metadata & enforced permissions
        PDDocument.load(outcome.outputFile, userPwd).use { unlocked ->
            assertTrue(unlocked.isEncrypted)
            assertEquals(2, unlocked.numberOfPages)
            assertTrue(PdfMetadataSanitizer.verifyClean(unlocked))
            assertNotNull(unlocked.document.documentID)
            assertFalse(unlocked.currentAccessPermission.canExtractContent())
            assertTrue(unlocked.currentAccessPermission.canPrint())
        }
    }

    @Test
    fun aes128ModeUsesRealAesV4R4NotRc4AndStripsMetadata() {
        val sample = createMetadataRichSamplePdf("aes128_src.pdf")
        val outDir = tempFolder.newFolder("out_128")
        val scratch = tempFolder.newFolder("scratch_128")
        val userPwd = "CompatPass2026!"

        val outcome = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sample,
            originalDisplayName = "contract.pdf",
            sourcePassword = null,
            outputDir = outDir,
            scratchDir = scratch,
            request = EncryptRequest(
                userPassword = userPwd,
                algorithm = EncryptionAlgorithm.AES_128,
                stripMetadata = true
            )
        )

        assertTrue(outcome.verification.allPassed)
        // V=4, R=4 confirms AES-128 (RC4-128 would be V=2, R=3)
        assertEquals(4, outcome.verification.encryptVersion)
        assertEquals(4, outcome.verification.encryptRevision)

        PDDocument.load(outcome.outputFile, userPwd).use { doc ->
            assertTrue(PdfMetadataSanitizer.verifyClean(doc))
            assertEquals(2, doc.numberOfPages)
        }
    }

    @Test
    fun reEncryptingAlreadyEncryptedPdfWorksCleanly() {
        val sample = createMetadataRichSamplePdf("reenc_src.pdf")
        val outDir1 = tempFolder.newFolder("out_re1")
        val outDir2 = tempFolder.newFolder("out_re2")
        val scratch = tempFolder.newFolder("scratch_re")

        val first = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sample,
            originalDisplayName = "step1.pdf",
            sourcePassword = null,
            outputDir = outDir1,
            scratchDir = scratch,
            request = EncryptRequest(
                userPassword = "OldPassword123",
                algorithm = EncryptionAlgorithm.AES_128,
                stripMetadata = false
            )
        )

        // Inspecting without password should ask for source password
        val needsPwd = PdfSecurityEngine.inspectPdf(first.outputFile, "step1.pdf", null, scratch)
        assertTrue(needsPwd is PdfInspectionResult.NeedsSourcePassword)

        // Re-encrypt with new AES-256 password + metadata wipe
        val second = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = first.outputFile,
            originalDisplayName = "step2.pdf",
            sourcePassword = "OldPassword123",
            outputDir = outDir2,
            scratchDir = scratch,
            request = EncryptRequest(
                userPassword = "NewStrongPassword!99",
                algorithm = EncryptionAlgorithm.AES_256,
                stripMetadata = true
            )
        )

        assertTrue(second.verification.allPassed)
        assertEquals(5, second.verification.encryptVersion)
        assertEquals(6, second.verification.encryptRevision)

        // Old password must no longer unlock the re-encrypted PDF
        try {
            PDDocument.load(second.outputFile, "OldPassword123").use {
                fail("Old password should not unlock re-encrypted PDF")
            }
        } catch (_: InvalidPasswordException) {
            // Expected
        }
    }

    @Test
    fun exclusiveSealPdfModeBlocksStandardPdfParsersAndStripsAllMetadata() {
        val sample = createMetadataRichSamplePdf("exclusive_src.pdf")
        val outDir = tempFolder.newFolder("out_excl")
        val scratch = tempFolder.newFolder("scratch_excl")
        val unsealedPdf = tempFolder.newFile("unsealed_check.pdf")
        val userPwd = "AndroidOnlyVault#99"

        val outcome = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sample,
            originalDisplayName = "内部协议.pdf",
            sourcePassword = null,
            outputDir = outDir,
            scratchDir = scratch,
            request = EncryptRequest(
                userPassword = userPwd,
                outputMode = OutputFormatMode.SEALPDF_EXCLUSIVE,
                stripMetadata = true,
                obfuscateFilename = false
            )
        )

        assertEquals(OutputFormatMode.SEALPDF_EXCLUSIVE, outcome.outputMode)
        assertTrue(outcome.outputDisplayName.endsWith(".sealpdf"))
        assertTrue(outcome.verification.allPassed)
        assertTrue(SealContainerCodec.isSealContainer(outcome.outputFile))
        assertTrue(outcome.sanitizationReport.totalRemovedItems >= 10)

        // Confirm raw container bytes contain neither %PDF header nor any leaked metadata
        val rawText = String(outcome.outputFile.readBytes(), StandardCharsets.ISO_8859_1)
        assertTrue(rawText.startsWith("SEALPDF1"))
        assertFalse(rawText.contains("%PDF-"))
        assertFalse(rawText.contains("Zhang San"))
        assertFalse(rawText.contains("EMP-998877"))

        // Confirm standard PDF readers (PDFBox / WeChat / WPS / Acrobat) CANNOT parse it
        try {
            PDDocument.load(outcome.outputFile, userPwd).use {
                fail("Standard PDF parser must NOT be able to open .sealpdf exclusive container")
            }
        } catch (_: Exception) {
            // Expected
        }

        // Confirm SealContainerCodec unseals cleanly to a 100% metadata-free PDF
        SealContainerCodec.unsealFile(outcome.outputFile, unsealedPdf, userPwd)
        PDDocument.load(unsealedPdf).use { doc ->
            assertEquals(2, doc.numberOfPages)
            assertTrue(PdfMetadataSanitizer.verifyClean(doc))
        }
    }
}
