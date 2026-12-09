package cn.sealpdf.app.core.crypto

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class SealContainerHeader(
    val formatVersion: Int,
    val kdfId: Int,
    val argon2Iterations: Int,
    val argon2MemoryKiB: Int,
    val argon2Parallelism: Int,
    val policyFlags: Int,
    val chunkSizeBytes: Int,
    val salt: ByteArray,
    val baseNonce: ByteArray,
    val originalPageCount: Int,
    val originalPlaintextLength: Long,
    val rawHeaderBytes: ByteArray
) {
    val enforceFlagSecure: Boolean get() = (policyFlags and POLICY_ENFORCE_FLAG_SECURE) != 0
    val disallowPlaintextExport: Boolean get() = (policyFlags and POLICY_NO_PLAINTEXT_EXPORT) != 0

    companion object {
        const val POLICY_ENFORCE_FLAG_SECURE = 1 shl 0
        const val POLICY_NO_PLAINTEXT_EXPORT = 1 shl 1
    }
}

class InvalidSealPasswordException(message: String = "口令不正确或密匣文件已被篡改") : Exception(message)

/**
 * Authenticated, streaming binary container codec for SealPDF Exclusive Mode (`.sealpdf`).
 *
 * Security design:
 * - Magic header `SEALPDF1` (not a PDF — WeChat, WPS, Acrobat, and browsers cannot open it).
 * - Memory-hard KDF: Argon2id (32 MiB, 3 iterations, parallelism 1, 128-bit random salt).
 * - Authenticated Encryption: Chunked AES-256-GCM (64 KiB chunks) with per-chunk derived
 *   96-bit nonces and AAD binding header bytes, chunk index, and final-chunk marker to
 *   prevent reordering, truncation, or bit-flipping tampering.
 */
object SealContainerCodec {

    private val MAGIC = "SEALPDF1".toByteArray(StandardCharsets.US_ASCII)
    const val HEADER_SIZE_BYTES = 64
    private const val FORMAT_VERSION_1 = 1
    private const val KDF_ARGON2ID = 1
    private const val DEFAULT_ARGON2_ITERATIONS = 3
    private const val DEFAULT_ARGON2_MEMORY_KIB = 32 * 1024 // 32 MiB
    private const val DEFAULT_ARGON2_PARALLELISM = 1
    private const val DEFAULT_CHUNK_SIZE = 64 * 1024 // 64 KiB
    private const val SALT_LEN = 16
    private const val NONCE_LEN = 12
    private const val KEY_LEN = 32
    private const val GCM_TAG_BITS = 128
    private const val GCM_TAG_BYTES = 16

    private val secureRandom = SecureRandom()

    fun isSealContainer(file: File): Boolean {
        if (!file.exists() || file.length() < HEADER_SIZE_BYTES) return false
        return runCatching {
            val magicBuf = ByteArray(MAGIC.size)
            FileInputStream(file).use { input ->
                val read = input.read(magicBuf)
                read == MAGIC.size && magicBuf.contentEquals(MAGIC)
            }
        }.getOrDefault(false)
    }

    fun readHeader(file: File): SealContainerHeader {
        if (!file.exists() || file.length() < HEADER_SIZE_BYTES) {
            throw IOException("无效的密匣文件：文件长度不足")
        }
        val raw = ByteArray(HEADER_SIZE_BYTES)
        FileInputStream(file).use { input ->
            DataInputStream(input).readFully(raw)
        }
        val header = parseHeaderBytes(raw)
        if (header.originalPlaintextLength > file.length() - HEADER_SIZE_BYTES) {
            throw IOException("密匣头声明长度超出文件实际大小")
        }
        return header
    }

    fun sealFile(
        plaintextPdfFile: File,
        outputSealFile: File,
        password: String,
        pageCount: Int,
        argon2MemoryKiB: Int = DEFAULT_ARGON2_MEMORY_KIB,
        argon2Iterations: Int = DEFAULT_ARGON2_ITERATIONS
    ): SealContainerHeader {
        SecurityProviderBootstrap.ensureInitialized()
        require(password.isNotEmpty()) { "口令不能为空" }
        require(plaintextPdfFile.exists() && plaintextPdfFile.length() > 0L) { "待封缄 PDF 不能为空" }

        val salt = ByteArray(SALT_LEN).also { secureRandom.nextBytes(it) }
        val baseNonce = ByteArray(NONCE_LEN).also { secureRandom.nextBytes(it) }
        val plaintextLen = plaintextPdfFile.length()
        val policyFlags = SealContainerHeader.POLICY_ENFORCE_FLAG_SECURE or
            SealContainerHeader.POLICY_NO_PLAINTEXT_EXPORT

        val headerBytes = buildHeaderBytes(
            iterations = argon2Iterations,
            memoryKiB = argon2MemoryKiB,
            parallelism = DEFAULT_ARGON2_PARALLELISM,
            policyFlags = policyFlags,
            chunkSize = DEFAULT_CHUNK_SIZE,
            salt = salt,
            baseNonce = baseNonce,
            pageCount = pageCount,
            plaintextLength = plaintextLen
        )

        val keyBytes = deriveArgon2idKey(
            password = password,
            salt = salt,
            iterations = argon2Iterations,
            memoryKiB = argon2MemoryKiB,
            parallelism = DEFAULT_ARGON2_PARALLELISM
        )

        try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            BufferedInputStream(FileInputStream(plaintextPdfFile), DEFAULT_CHUNK_SIZE).use { input ->
                BufferedOutputStream(FileOutputStream(outputSealFile), DEFAULT_CHUNK_SIZE).use { output ->
                    output.write(headerBytes)

                    val readBuf = ByteArray(DEFAULT_CHUNK_SIZE)
                    var bytesProcessed = 0L
                    var chunkIndex = 0L

                    while (bytesProcessed < plaintextLen) {
                        val toRead = (plaintextLen - bytesProcessed).coerceAtMost(DEFAULT_CHUNK_SIZE.toLong()).toInt()
                        val actuallyRead = readFullyUpTo(input, readBuf, toRead)
                        if (actuallyRead <= 0) break

                        bytesProcessed += actuallyRead
                        val isFinal = bytesProcessed >= plaintextLen
                        val chunkNonce = deriveChunkNonce(baseNonce, chunkIndex)
                        val aad = buildChunkAad(headerBytes, chunkIndex, isFinal)

                        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
                        cipher.updateAAD(aad)
                        val encryptedChunk = cipher.doFinal(readBuf, 0, actuallyRead)
                        output.write(encryptedChunk)

                        chunkIndex++
                    }

                    if (bytesProcessed != plaintextLen) {
                        throw IOException("读取待加密文件不完整")
                    }
                    output.flush()
                }
            }
        } finally {
            keyBytes.fill(0)
        }

        return parseHeaderBytes(headerBytes)
    }

    /**
     * Decrypts and authenticates a `.sealpdf` container to [outputPdfFile].
     * Throws [InvalidSealPasswordException] on wrong password OR any header/ciphertext tampering.
     */
    fun unsealFile(
        sealFile: File,
        outputPdfFile: File,
        password: String
    ): SealContainerHeader {
        SecurityProviderBootstrap.ensureInitialized()
        val header = readHeader(sealFile)
        val keyBytes = deriveArgon2idKey(
            password = password,
            salt = header.salt,
            iterations = header.argon2Iterations,
            memoryKiB = header.argon2MemoryKiB,
            parallelism = header.argon2Parallelism
        )

        try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            BufferedInputStream(FileInputStream(sealFile), header.chunkSizeBytes + GCM_TAG_BYTES).use { input ->
                val skipHeader = ByteArray(HEADER_SIZE_BYTES)
                DataInputStream(input).readFully(skipHeader)

                BufferedOutputStream(FileOutputStream(outputPdfFile), header.chunkSizeBytes).use { output ->
                    var remainingPlaintext = header.originalPlaintextLength
                    var chunkIndex = 0L
                    val encBuf = ByteArray(header.chunkSizeBytes + GCM_TAG_BYTES)

                    while (remainingPlaintext > 0L) {
                        val expectedPlainLen = remainingPlaintext.coerceAtMost(header.chunkSizeBytes.toLong()).toInt()
                        val expectedEncLen = expectedPlainLen + GCM_TAG_BYTES
                        val readEnc = readFullyUpTo(input, encBuf, expectedEncLen)
                        if (readEnc != expectedEncLen) {
                            throw InvalidSealPasswordException("密匣文件不完整或已被截断")
                        }

                        remainingPlaintext -= expectedPlainLen
                        val isFinal = remainingPlaintext == 0L
                        val chunkNonce = deriveChunkNonce(header.baseNonce, chunkIndex)
                        val aad = buildChunkAad(header.rawHeaderBytes, chunkIndex, isFinal)

                        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
                        cipher.updateAAD(aad)
                        val plainChunk = try {
                            cipher.doFinal(encBuf, 0, expectedEncLen)
                        } catch (_: AEADBadTagException) {
                            throw InvalidSealPasswordException()
                        }
                        output.write(plainChunk)
                        chunkIndex++
                    }

                    // Reject trailing appended junk bytes (tamper resistance)
                    if (input.read() != -1) {
                        throw InvalidSealPasswordException("密匣文件尾部存在异常附加数据")
                    }

                    output.flush()
                }
            }
        } catch (e: InvalidSealPasswordException) {
            outputPdfFile.delete()
            throw e
        } catch (e: Exception) {
            outputPdfFile.delete()
            throw e
        } finally {
            keyBytes.fill(0)
        }

        return header
    }

    private fun deriveArgon2idKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
        memoryKiB: Int,
        parallelism: Int
    ): ByteArray {
        val passwordBytes = password.toByteArray(StandardCharsets.UTF_8)
        return try {
            val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(iterations)
                .withMemoryAsKB(memoryKiB)
                .withParallelism(parallelism)
                .withSalt(salt)
                .build()
            val generator = Argon2BytesGenerator()
            generator.init(params)
            val key = ByteArray(KEY_LEN)
            generator.generateBytes(passwordBytes, key, 0, key.size)
            key
        } finally {
            passwordBytes.fill(0)
        }
    }

    private fun buildHeaderBytes(
        iterations: Int,
        memoryKiB: Int,
        parallelism: Int,
        policyFlags: Int,
        chunkSize: Int,
        salt: ByteArray,
        baseNonce: ByteArray,
        pageCount: Int,
        plaintextLength: Long
    ): ByteArray {
        val buffer = ByteBuffer.allocate(HEADER_SIZE_BYTES).order(ByteOrder.BIG_ENDIAN)
        buffer.put(MAGIC)                          // 0..7 (8)
        buffer.put(FORMAT_VERSION_1.toByte())      // 8 (1)
        buffer.put(KDF_ARGON2ID.toByte())          // 9 (1)
        buffer.putShort(iterations.toShort())      // 10..11 (2)
        buffer.putInt(memoryKiB)                   // 12..15 (4)
        buffer.put(parallelism.toByte())           // 16 (1)
        buffer.put(policyFlags.toByte())           // 17 (1)
        buffer.putShort(0)                         // 18..19 (2 reserved)
        buffer.putInt(chunkSize)                   // 20..23 (4)
        buffer.put(salt)                           // 24..39 (16)
        buffer.put(baseNonce)                      // 40..51 (12)
        buffer.putInt(pageCount)                   // 52..55 (4)
        buffer.putLong(plaintextLength)            // 56..63 (8)
        return buffer.array()
    }

    private fun parseHeaderBytes(raw: ByteArray): SealContainerHeader {
        val buffer = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN)
        val magic = ByteArray(MAGIC.size)
        buffer.get(magic)
        if (!magic.contentEquals(MAGIC)) {
            throw IOException("文件不是有效的 SealPDF 密匣格式")
        }
        val version = buffer.get().toInt() and 0xFF
        if (version != FORMAT_VERSION_1) {
            throw IOException("不支持的密匣容器版本：v$version")
        }
        val kdfId = buffer.get().toInt() and 0xFF
        if (kdfId != KDF_ARGON2ID) {
            throw IOException("不支持的密钥派生算法：$kdfId")
        }
        val iterations = buffer.short.toInt() and 0xFFFF
        if (iterations !in 1..20) {
            throw IOException("密匣密钥派生迭代参数超出安全范围：$iterations")
        }
        val memoryKiB = buffer.int
        if (memoryKiB !in 4096..(128 * 1024)) {
            throw IOException("密匣密钥派生内存参数超出安全范围：${memoryKiB} KiB")
        }
        val parallelism = buffer.get().toInt() and 0xFF
        if (parallelism !in 1..4) {
            throw IOException("密匣密钥派生并发参数超出安全范围：$parallelism")
        }
        val policyFlags = buffer.get().toInt() and 0xFF
        buffer.short // reserved
        val chunkSize = buffer.int
        if (chunkSize < 4096 || chunkSize > 4 * 1024 * 1024) {
            throw IOException("密匣分块尺寸异常：$chunkSize")
        }
        val salt = ByteArray(SALT_LEN).also { buffer.get(it) }
        val baseNonce = ByteArray(NONCE_LEN).also { buffer.get(it) }
        val pageCount = buffer.int
        val plaintextLength = buffer.long
        if (plaintextLength <= 0L) {
            throw IOException("密匣内容长度无效")
        }

        return SealContainerHeader(
            formatVersion = version,
            kdfId = kdfId,
            argon2Iterations = iterations,
            argon2MemoryKiB = memoryKiB,
            argon2Parallelism = parallelism,
            policyFlags = policyFlags,
            chunkSizeBytes = chunkSize,
            salt = salt,
            baseNonce = baseNonce,
            originalPageCount = pageCount,
            originalPlaintextLength = plaintextLength,
            rawHeaderBytes = raw.copyOf()
        )
    }

    private fun deriveChunkNonce(baseNonce: ByteArray, chunkIndex: Long): ByteArray {
        val nonce = baseNonce.copyOf()
        // XOR 64-bit big-endian chunkIndex into the last 8 bytes of the 12-byte GCM nonce
        for (i in 0 until 8) {
            val shift = (7 - i) * 8
            val indexByte = ((chunkIndex ushr shift) and 0xFFL).toInt()
            nonce[4 + i] = (nonce[4 + i].toInt() xor indexByte).toByte()
        }
        return nonce
    }

    private fun buildChunkAad(headerBytes: ByteArray, chunkIndex: Long, isFinal: Boolean): ByteArray {
        val aad = ByteBuffer.allocate(headerBytes.size + 9).order(ByteOrder.BIG_ENDIAN)
        aad.put(headerBytes)
        aad.putLong(chunkIndex)
        aad.put(if (isFinal) 1.toByte() else 0.toByte())
        return aad.array()
    }

    private fun readFullyUpTo(input: BufferedInputStream, target: ByteArray, length: Int): Int {
        var total = 0
        while (total < length) {
            val n = input.read(target, total, length - total)
            if (n < 0) break
            total += n
        }
        return total
    }
}
