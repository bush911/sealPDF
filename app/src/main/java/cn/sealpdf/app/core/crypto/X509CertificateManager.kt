package cn.sealpdf.app.core.crypto

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.ExtendedKeyUsage
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.KeyPurposeId
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.Base64
import java.util.Date

data class ParsedCertificateInfo(
    val commonName: String,
    val subjectDn: String,
    val issuerDn: String,
    val sha256Fingerprint: String,
    val notBeforeMillis: Long,
    val notAfterMillis: Long,
    val keyAlgorithm: String,
    val keyBitLength: Int,
    val serialHex: String
)

data class GeneratedIdentityBundle(
    val alias: String,
    val certificate: X509Certificate,
    val certInfo: ParsedCertificateInfo,
    val pkcs12Bytes: ByteArray,
    val cerDerBytes: ByteArray,
    val cerPemText: String
)

data class ImportedPkcs12Identity(
    val alias: String,
    val certificate: X509Certificate,
    val privateKey: PrivateKey,
    val certInfo: ParsedCertificateInfo
)

/**
 * Pure-local X.509 v3 / PKCS#12 certificate generator, parser, and validator backed by BouncyCastle.
 *
 * Generated certificates include standard `KeyUsage(keyEncipherment | dataEncipherment)` extensions
 * so Adobe Acrobat Reader, Foxit PDF, and PdfBox-Android all recognize them for ISO 32000 PKCS#7
 * public-key PDF encryption.
 */
object X509CertificateManager {

    private val secureRandom = SecureRandom()
    private const val DEFAULT_VALIDITY_YEARS = 10L
    private const val RSA_KEY_SIZE = 2048

    fun generateSelfSignedIdentity(
        displayName: String,
        pkcs12Password: String,
        alias: String = "sealpdf"
    ): GeneratedIdentityBundle {
        SecurityProviderBootstrap.ensureInitialized()
        val cleanName = displayName.trim().ifBlank { "SealPDF User" }
        val cleanAlias = alias.trim().ifBlank { "sealpdf" }

        val keyGen = KeyPairGenerator.getInstance("RSA", BouncyCastleProvider.PROVIDER_NAME)
        keyGen.initialize(RSA_KEY_SIZE, secureRandom)
        val keyPair = keyGen.generateKeyPair()

        val now = System.currentTimeMillis()
        val notBefore = Date(now - 60_000L) // 1 min clock-skew cushion
        val notAfter = Date(now + DEFAULT_VALIDITY_YEARS * 365L * 24L * 3600L * 1000L)
        val serial = BigInteger(128, secureRandom).abs().let {
            if (it == BigInteger.ZERO) BigInteger.ONE else it
        }

        val escapedCn = cleanName.replace(",", "\\,").replace("=", "\\=")
        val subject = X500Name("CN=$escapedCn, O=SealPDF Local Identity")

        val certBuilder = JcaX509v3CertificateBuilder(
            subject,
            serial,
            notBefore,
            notAfter,
            subject,
            keyPair.public
        )
        certBuilder.addExtension(
            Extension.basicConstraints,
            true,
            BasicConstraints(false)
        )
        // Crucial for Adobe Acrobat / Foxit / PDFBox PKCS#7 recipient compatibility
        certBuilder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.keyEncipherment or KeyUsage.dataEncipherment or KeyUsage.digitalSignature)
        )
        certBuilder.addExtension(
            Extension.extendedKeyUsage,
            false,
            ExtendedKeyUsage(KeyPurposeId.id_kp_emailProtection)
        )

        val signer = JcaContentSignerBuilder("SHA256withRSA")
            .setProvider(BouncyCastleProvider.PROVIDER_NAME)
            .build(keyPair.private)

        val cert = JcaX509CertificateConverter()
            .setProvider(BouncyCastleProvider.PROVIDER_NAME)
            .getCertificate(certBuilder.build(signer))

        val pkcs12Bytes = packPkcs12(
            alias = cleanAlias,
            privateKey = keyPair.private,
            certificate = cert,
            password = pkcs12Password
        )
        val cerDerBytes = cert.encoded
        val cerPemText = encodeCertificateToPem(cerDerBytes)

        return GeneratedIdentityBundle(
            alias = cleanAlias,
            certificate = cert,
            certInfo = inspectCertificate(cert),
            pkcs12Bytes = pkcs12Bytes,
            cerDerBytes = cerDerBytes,
            cerPemText = cerPemText
        )
    }

    fun packPkcs12(
        alias: String,
        privateKey: PrivateKey,
        certificate: X509Certificate,
        password: String
    ): ByteArray {
        SecurityProviderBootstrap.ensureInitialized()
        val keyStore = KeyStore.getInstance("PKCS12", BouncyCastleProvider.PROVIDER_NAME)
        keyStore.load(null, null)
        val pwdChars = password.toCharArray()
        return try {
            keyStore.setKeyEntry(alias, privateKey, pwdChars, arrayOf(certificate))
            val out = ByteArrayOutputStream()
            keyStore.store(out, pwdChars)
            out.toByteArray()
        } finally {
            pwdChars.fill('\u0000')
        }
    }

    /**
     * Parses a standard DER or PEM encoded X.509 certificate (`.cer`, `.crt`, `.pem`).
     */
    fun parsePublicCertificate(bytes: ByteArray): X509Certificate {
        SecurityProviderBootstrap.ensureInitialized()
        val cf = CertificateFactory.getInstance("X.509", BouncyCastleProvider.PROVIDER_NAME)
        val cert = cf.generateCertificate(ByteArrayInputStream(bytes)) as? X509Certificate
            ?: error("文件内容不是有效的 X.509 公钥证书")
        return cert
    }

    /**
     * Loads and validates a PKCS#12 (`.p12` / `.pfx`) identity file using [password].
     */
    fun loadPkcs12Identity(pkcs12Bytes: ByteArray, password: String): ImportedPkcs12Identity {
        SecurityProviderBootstrap.ensureInitialized()
        val keyStore = KeyStore.getInstance("PKCS12", BouncyCastleProvider.PROVIDER_NAME)
        val pwdChars = password.toCharArray()
        try {
            keyStore.load(ByteArrayInputStream(pkcs12Bytes), pwdChars)
            val aliases = keyStore.aliases()
            while (aliases.hasMoreElements()) {
                val alias = aliases.nextElement()
                if (keyStore.isKeyEntry(alias)) {
                    val key = keyStore.getKey(alias, pwdChars) as? PrivateKey ?: continue
                    val cert = keyStore.getCertificate(alias) as? X509Certificate ?: continue
                    return ImportedPkcs12Identity(
                        alias = alias,
                        certificate = cert,
                        privateKey = key,
                        certInfo = inspectCertificate(cert)
                    )
                }
            }
            error("此 PKCS#12 文件中未找到有效的私钥与证书条目")
        } finally {
            pwdChars.fill('\u0000')
        }
    }

    fun inspectCertificate(cert: X509Certificate): ParsedCertificateInfo {
        val subjectDn = cert.subjectX500Principal.name
        val issuerDn = cert.issuerX500Principal.name
        val commonName = extractCn(subjectDn) ?: subjectDn.take(40)
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        val fingerprint = digest.joinToString(":") { "%02X".format(it) }
        val keyBits = when (val pub = cert.publicKey) {
            is RSAPublicKey -> pub.modulus.bitLength()
            else -> pub.encoded.size * 8
        }
        return ParsedCertificateInfo(
            commonName = commonName,
            subjectDn = subjectDn,
            issuerDn = issuerDn,
            sha256Fingerprint = fingerprint,
            notBeforeMillis = cert.notBefore.time,
            notAfterMillis = cert.notAfter.time,
            keyAlgorithm = cert.publicKey.algorithm,
            keyBitLength = keyBits,
            serialHex = cert.serialNumber.toString(16).uppercase()
        )
    }

    fun encodeCertificateToPem(derBytes: ByteArray): String {
        val b64 = Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(derBytes)
        return "-----BEGIN CERTIFICATE-----\n$b64\n-----END CERTIFICATE-----\n"
    }

    private fun extractCn(dn: String): String? {
        val match = Regex("(?:^|,\\s*)CN=([^,]+)").find(dn) ?: return null
        return match.groupValues[1].replace("\\,", ",").replace("\\=", "=").trim()
            .takeIf { it.isNotBlank() }
    }
}
