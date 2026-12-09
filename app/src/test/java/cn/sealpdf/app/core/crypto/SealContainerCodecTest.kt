package cn.sealpdf.app.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.RandomAccessFile
import kotlin.random.Random

class SealContainerCodecTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setUp() {
        SecurityProviderBootstrap.ensureInitialized()
    }

    @Test
    fun multiChunkSealAndUnsealRoundTripsExactly() {
        // 190 KiB payload exercises 3 chunks (64K + 64K + 62K)
        val rawPayload = Random(20261209).nextBytes(190 * 1024)
        val inputFile = tempFolder.newFile("plain_multi.pdf").apply { writeBytes(rawPayload) }
        val sealedFile = tempFolder.newFile("sealed_multi.sealpdf")
        val restoredFile = tempFolder.newFile("restored_multi.pdf")

        val header = SealContainerCodec.sealFile(
            plaintextPdfFile = inputFile,
            outputSealFile = sealedFile,
            password = "VaultPassword#2026",
            pageCount = 7
        )

        assertTrue(SealContainerCodec.isSealContainer(sealedFile))
        assertEquals(7, header.originalPageCount)
        assertEquals(rawPayload.size.toLong(), header.originalPlaintextLength)
        assertTrue(header.enforceFlagSecure)
        assertTrue(header.disallowPlaintextExport)

        val unsealedHeader = SealContainerCodec.unsealFile(
            sealFile = sealedFile,
            outputPdfFile = restoredFile,
            password = "VaultPassword#2026"
        )
        assertEquals(7, unsealedHeader.originalPageCount)
        assertArrayEquals(rawPayload, restoredFile.readBytes())
    }

    @Test
    fun wrongPasswordAndSingleBitTamperAreRejectedImmediately() {
        val rawPayload = "%PDF-1.7\nConfidential Content Body".toByteArray()
        val inputFile = tempFolder.newFile("small.pdf").apply { writeBytes(rawPayload) }
        val sealedFile = tempFolder.newFile("small.sealpdf")
        val outFile = tempFolder.newFile("out.pdf")

        SealContainerCodec.sealFile(
            plaintextPdfFile = inputFile,
            outputSealFile = sealedFile,
            password = "CorrectPassword!",
            pageCount = 1
        )

        // Wrong password must fail with InvalidSealPasswordException
        try {
            SealContainerCodec.unsealFile(sealedFile, outFile, "WrongPassword!")
            fail("Wrong password must be rejected")
        } catch (_: InvalidSealPasswordException) {
            assertFalse("Output file must be deleted on decryption failure", outFile.exists())
        }

        // Flip 1 bit in ciphertext body -> GCM auth tag MUST reject it
        val tamperedBody = tempFolder.newFile("tampered_body.sealpdf")
        sealedFile.copyTo(tamperedBody, overwrite = true)
        RandomAccessFile(tamperedBody, "rw").use { raf ->
            raf.seek(SealContainerCodec.HEADER_SIZE_BYTES.toLong() + 5L)
            val b = raf.readByte().toInt()
            raf.seek(SealContainerCodec.HEADER_SIZE_BYTES.toLong() + 5L)
            raf.writeByte(b xor 0x01)
        }
        try {
            SealContainerCodec.unsealFile(tamperedBody, outFile, "CorrectPassword!")
            fail("Bit-flipped ciphertext must be rejected by GCM")
        } catch (_: InvalidSealPasswordException) {
            // Expected
        }

        // Flip 1 bit in header policyFlags -> AAD binding MUST reject it
        val tamperedHeader = tempFolder.newFile("tampered_header.sealpdf")
        sealedFile.copyTo(tamperedHeader, overwrite = true)
        RandomAccessFile(tamperedHeader, "rw").use { raf ->
            raf.seek(17L) // policyFlags byte
            raf.writeByte(0)
        }
        try {
            SealContainerCodec.unsealFile(tamperedHeader, outFile, "CorrectPassword!")
            fail("Tampered policyFlags header must be rejected by GCM AAD")
        } catch (_: InvalidSealPasswordException) {
            // Expected
        }
    }

    @Test
    fun maliciouslyInflatedArgon2HeaderIsRejectedBeforeAllocation() {
        val rawPayload = "%PDF-1.7\nSafe".toByteArray()
        val inputFile = tempFolder.newFile("dos_src.pdf").apply { writeBytes(rawPayload) }
        val sealedFile = tempFolder.newFile("dos.sealpdf")
        val outFile = tempFolder.newFile("dos_out.pdf")

        SealContainerCodec.sealFile(
            plaintextPdfFile = inputFile,
            outputSealFile = sealedFile,
            password = "Pwd!",
            pageCount = 1
        )

        // Forge 2 GiB Argon2 memory parameter in header (offset 12..15)
        RandomAccessFile(sealedFile, "rw").use { raf ->
            raf.seek(12L)
            raf.writeInt(2 * 1024 * 1024)
        }

        try {
            SealContainerCodec.unsealFile(sealedFile, outFile, "Pwd!")
            fail("Oversized Argon2 memory parameter must be rejected immediately")
        } catch (e: java.io.IOException) {
            assertTrue(e.message.orEmpty().contains("内存参数"))
        }
    }
}
