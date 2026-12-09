package cn.sealpdf.app.core.pdf

import cn.sealpdf.app.core.crypto.DocumentPermissions
import cn.sealpdf.app.core.crypto.EncryptRequest
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.crypto.SecurityProviderBootstrap
import cn.sealpdf.app.core.crypto.SelfVerifyCertificateKey
import cn.sealpdf.app.core.crypto.X509CertificateManager
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

class PdfCertificateEncryptionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setUp() {
        SecurityProviderBootstrap.ensureInitialized()
    }

    private fun createSamplePdf(name: String): File {
        val file = tempFolder.newFile(name)
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.addPage(PDPage())
            doc.documentInformation = PDDocumentInformation().apply {
                author = "Secret Cert Author"
                creator = "Confidential Office"
                setCustomMetadataValue("ProjectCode", "PROJ-X509")
            }
            val xmp = "<x:xmpmeta>CertSecretXmp</x:xmpmeta>".toByteArray(StandardCharsets.UTF_8)
            doc.documentCatalog.metadata = PDMetadata(doc, ByteArrayInputStream(xmp))
            doc.save(file)
        }
        return file
    }

    @Test
    fun generateParseAndRoundTripX509AndPkcs12Identity() {
        val bundle = X509CertificateManager.generateSelfSignedIdentity(
            displayName = "Alice Phone",
            pkcs12Password = "AliceKeyPwd!2026"
        )
        assertEquals("Alice Phone", bundle.certInfo.commonName)
        assertEquals(2048, bundle.certInfo.keyBitLength)
        assertTrue(bundle.certInfo.sha256Fingerprint.contains(":"))

        // Parse back from DER & PEM
        val parsedDer = X509CertificateManager.parsePublicCertificate(bundle.cerDerBytes)
        val parsedPem = X509CertificateManager.parsePublicCertificate(bundle.cerPemText.toByteArray(StandardCharsets.UTF_8))
        assertEquals(bundle.certInfo.sha256Fingerprint, X509CertificateManager.inspectCertificate(parsedDer).sha256Fingerprint)
        assertEquals(bundle.certInfo.sha256Fingerprint, X509CertificateManager.inspectCertificate(parsedPem).sha256Fingerprint)

        // Load back PKCS#12 identity
        val imported = X509CertificateManager.loadPkcs12Identity(bundle.pkcs12Bytes, "AliceKeyPwd!2026")
        assertEquals(bundle.certInfo.sha256Fingerprint, imported.certInfo.sha256Fingerprint)
    }

    @Test
    fun multiRecipientPkcs7CertificateEncryptionAes256WorksAndBlocksUnauthorizedKey() {
        val alice = X509CertificateManager.generateSelfSignedIdentity("Alice", "AlicePwd123")
        val bob = X509CertificateManager.generateSelfSignedIdentity("Bob", "BobPwd456")
        val charlie = X509CertificateManager.generateSelfSignedIdentity("Charlie", "CharliePwd789")

        val aliceP12 = tempFolder.newFile("alice.p12").apply { writeBytes(alice.pkcs12Bytes) }
        val bobP12 = tempFolder.newFile("bob.p12").apply { writeBytes(bob.pkcs12Bytes) }
        val charlieP12 = tempFolder.newFile("charlie.p12").apply { writeBytes(charlie.pkcs12Bytes) }

        val sourcePdf = createSamplePdf("cert_src_256.pdf")
        val outDir = tempFolder.newFolder("out_cert_256")
        val scratch = tempFolder.newFolder("scratch_cert_256")

        val outcome = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sourcePdf,
            originalDisplayName = "机密方案.pdf",
            sourcePassword = null,
            outputDir = outDir,
            scratchDir = scratch,
            request = EncryptRequest(
                credentialMode = ProtectionCredentialMode.CERTIFICATE,
                recipientCertificates = listOf(alice.certificate, bob.certificate),
                recipientDisplayNames = listOf("Alice", "Bob"),
                selfVerifyKey = SelfVerifyCertificateKey(aliceP12, "AlicePwd123", alice.alias),
                algorithm = EncryptionAlgorithm.AES_256,
                stripMetadata = true,
                permissions = DocumentPermissions(allowPrint = true, allowCopyContent = false)
            )
        )

        assertTrue(outcome.verification.allPassed)
        assertEquals(ProtectionCredentialMode.CERTIFICATE, outcome.credentialMode)
        assertTrue(PdfSecurityEngine.isCertificateEncryptedPdf(outcome.outputFile))
        assertTrue(outcome.sanitizationReport.totalRemovedItems >= 4)

        // Raw file bytes must NOT leak stripped metadata
        val raw = String(outcome.outputFile.readBytes(), StandardCharsets.ISO_8859_1)
        assertFalse(raw.contains("Secret Cert Author"))
        assertFalse(raw.contains("PROJ-X509"))

        // Passwordless open MUST fail
        try {
            PDDocument.load(outcome.outputFile).use {
                fail("Certificate-encrypted PDF must NOT open without private key")
            }
        } catch (_: Exception) {
            // Expected
        }

        // Bob (authorized recipient #2) MUST decrypt cleanly with zero document password!
        FileInputStream(bobP12).use { bobStream ->
            PDDocument.load(outcome.outputFile, "BobPwd456", bobStream, bob.alias).use { doc ->
                assertTrue(doc.isEncrypted)
                assertEquals(2, doc.numberOfPages)
                assertTrue(PdfMetadataSanitizer.verifyClean(doc))
                assertFalse(doc.currentAccessPermission.canExtractContent())
            }
        }

        // Charlie (unauthorized third party) MUST fail to decrypt!
        try {
            FileInputStream(charlieP12).use { charlieStream ->
                PDDocument.load(outcome.outputFile, "CharliePwd789", charlieStream, charlie.alias).use {
                    fail("Unauthorized certificate Charlie must NOT decrypt PDF")
                }
            }
        } catch (_: Exception) {
            // Expected
        }
    }

    @Test
    fun pkcs7CertificateEncryptionAes128CompatibilityModeWorks() {
        val alice = X509CertificateManager.generateSelfSignedIdentity("Alice128", "Pwd128!")
        val aliceP12 = tempFolder.newFile("alice128.p12").apply { writeBytes(alice.pkcs12Bytes) }
        val sourcePdf = createSamplePdf("cert_src_128.pdf")
        val outDir = tempFolder.newFolder("out_cert_128")
        val scratch = tempFolder.newFolder("scratch_cert_128")

        val outcome = PdfSecurityEngine.encryptAndSanitize(
            sourceFile = sourcePdf,
            originalDisplayName = "compat_cert.pdf",
            sourcePassword = null,
            outputDir = outDir,
            scratchDir = scratch,
            request = EncryptRequest(
                credentialMode = ProtectionCredentialMode.CERTIFICATE,
                recipientCertificates = listOf(alice.certificate),
                recipientDisplayNames = listOf("Alice128"),
                selfVerifyKey = SelfVerifyCertificateKey(aliceP12, "Pwd128!", alice.alias),
                algorithm = EncryptionAlgorithm.AES_128,
                stripMetadata = true
            )
        )

        assertTrue(outcome.verification.allPassed)
        assertTrue(PdfSecurityEngine.isCertificateEncryptedPdf(outcome.outputFile))
    }
}
