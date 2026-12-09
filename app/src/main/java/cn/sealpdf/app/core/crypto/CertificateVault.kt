package cn.sealpdf.app.core.crypto

import android.content.Context
import cn.sealpdf.app.core.pdf.TempFileVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.cert.X509Certificate
import java.util.UUID

data class StoredIdentityCert(
    val id: String,
    val label: String,
    val alias: String,
    val commonName: String,
    val sha256Fingerprint: String,
    val notAfterMillis: Long,
    val keyBitLength: Int,
    val p12FileName: String,
    val cerFileName: String,
    val autoUnlockEnabled: Boolean,
    val createdAtMillis: Long
)

data class StoredRecipientCert(
    val id: String,
    val label: String,
    val commonName: String,
    val issuerDn: String,
    val sha256Fingerprint: String,
    val notAfterMillis: Long,
    val keyBitLength: Int,
    val cerFileName: String,
    val addedAtMillis: Long
)

/**
 * Local app-private repository for:
 * 1. User's own PKCS#12 identities (`.p12` private key + `.cer` public cert) for decrypting
 *    certificate-encrypted PDFs (and optionally encrypting to self).
 * 2. Recipient X.509 public certificates (`.cer/.crt/.pem`) for ISO 32000 PKCS#7 encryption.
 */
class CertificateVault(context: Context) {

    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "cert_vault").apply { mkdirs() }
    private val identitiesDir = File(rootDir, "identities").apply { mkdirs() }
    private val recipientsDir = File(rootDir, "recipients").apply { mkdirs() }
    private val indexFile = File(rootDir, "vault_index.json")
    private val passphraseVault = KeystorePassphraseVault(appContext)

    private val _identities = MutableStateFlow<List<StoredIdentityCert>>(emptyList())
    val identities: StateFlow<List<StoredIdentityCert>> = _identities.asStateFlow()

    private val _recipients = MutableStateFlow<List<StoredRecipientCert>>(emptyList())
    val recipients: StateFlow<List<StoredRecipientCert>> = _recipients.asStateFlow()

    init {
        reloadFromDisk()
    }

    @Synchronized
    fun reloadFromDisk() {
        if (!indexFile.exists()) {
            _identities.value = emptyList()
            _recipients.value = emptyList()
            return
        }
        runCatching {
            val root = JSONObject(indexFile.readText())
            val idList = mutableListOf<StoredIdentityCert>()
            val idArr = root.optJSONArray("identities") ?: JSONArray()
            for (i in 0 until idArr.length()) {
                val obj = idArr.getJSONObject(i)
                val p12Name = obj.getString("p12FileName")
                val cerName = obj.getString("cerFileName")
                if (!File(identitiesDir, p12Name).exists() || !File(identitiesDir, cerName).exists()) continue
                val id = obj.getString("id")
                idList += StoredIdentityCert(
                    id = id,
                    label = obj.getString("label"),
                    alias = obj.getString("alias"),
                    commonName = obj.getString("commonName"),
                    sha256Fingerprint = obj.getString("sha256Fingerprint"),
                    notAfterMillis = obj.getLong("notAfterMillis"),
                    keyBitLength = obj.optInt("keyBitLength", 2048),
                    p12FileName = p12Name,
                    cerFileName = cerName,
                    autoUnlockEnabled = obj.optBoolean("autoUnlockEnabled", false) &&
                        passphraseVault.hasPassphrase(id),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }

            val recList = mutableListOf<StoredRecipientCert>()
            val recArr = root.optJSONArray("recipients") ?: JSONArray()
            for (i in 0 until recArr.length()) {
                val obj = recArr.getJSONObject(i)
                val cerName = obj.getString("cerFileName")
                if (!File(recipientsDir, cerName).exists()) continue
                recList += StoredRecipientCert(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    commonName = obj.getString("commonName"),
                    issuerDn = obj.optString("issuerDn", ""),
                    sha256Fingerprint = obj.getString("sha256Fingerprint"),
                    notAfterMillis = obj.getLong("notAfterMillis"),
                    keyBitLength = obj.optInt("keyBitLength", 2048),
                    cerFileName = cerName,
                    addedAtMillis = obj.optLong("addedAtMillis", System.currentTimeMillis())
                )
            }

            _identities.value = idList
            _recipients.value = recList
        }
    }

    @Synchronized
    fun generateAndStoreIdentity(
        displayName: String,
        pkcs12Password: String,
        enablePasswordlessAutoUnlock: Boolean
    ): StoredIdentityCert {
        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val bundle = X509CertificateManager.generateSelfSignedIdentity(
            displayName = displayName,
            pkcs12Password = pkcs12Password,
            alias = "sealpdf"
        )
        val p12FileName = "id_$id.p12"
        val cerFileName = "id_$id.cer"
        File(identitiesDir, p12FileName).writeBytes(bundle.pkcs12Bytes)
        File(identitiesDir, cerFileName).writeBytes(bundle.cerDerBytes)

        val autoUnlockSaved = if (enablePasswordlessAutoUnlock) {
            passphraseVault.savePassphrase(id, pkcs12Password)
        } else {
            false
        }

        val entry = StoredIdentityCert(
            id = id,
            label = displayName.trim().ifBlank { bundle.certInfo.commonName },
            alias = bundle.alias,
            commonName = bundle.certInfo.commonName,
            sha256Fingerprint = bundle.certInfo.sha256Fingerprint,
            notAfterMillis = bundle.certInfo.notAfterMillis,
            keyBitLength = bundle.certInfo.keyBitLength,
            p12FileName = p12FileName,
            cerFileName = cerFileName,
            autoUnlockEnabled = autoUnlockSaved,
            createdAtMillis = System.currentTimeMillis()
        )
        _identities.value = listOf(entry) + _identities.value
        persistIndex()
        return entry
    }

    @Synchronized
    fun importPkcs12Identity(
        pkcs12Bytes: ByteArray,
        pkcs12Password: String,
        customLabel: String?,
        enablePasswordlessAutoUnlock: Boolean
    ): StoredIdentityCert {
        val imported = X509CertificateManager.loadPkcs12Identity(pkcs12Bytes, pkcs12Password)
        val duplicate = _identities.value.firstOrNull {
            it.sha256Fingerprint == imported.certInfo.sha256Fingerprint
        }
        if (duplicate != null) {
            if (enablePasswordlessAutoUnlock) {
                passphraseVault.savePassphrase(duplicate.id, pkcs12Password)
                updateIdentityAutoUnlock(duplicate.id, true)
            }
            return _identities.value.first { it.id == duplicate.id }
        }

        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val p12FileName = "id_$id.p12"
        val cerFileName = "id_$id.cer"
        File(identitiesDir, p12FileName).writeBytes(pkcs12Bytes)
        File(identitiesDir, cerFileName).writeBytes(imported.certificate.encoded)

        val autoUnlockSaved = if (enablePasswordlessAutoUnlock) {
            passphraseVault.savePassphrase(id, pkcs12Password)
        } else {
            false
        }

        val entry = StoredIdentityCert(
            id = id,
            label = customLabel?.trim()?.takeIf { it.isNotBlank() } ?: imported.certInfo.commonName,
            alias = imported.alias,
            commonName = imported.certInfo.commonName,
            sha256Fingerprint = imported.certInfo.sha256Fingerprint,
            notAfterMillis = imported.certInfo.notAfterMillis,
            keyBitLength = imported.certInfo.keyBitLength,
            p12FileName = p12FileName,
            cerFileName = cerFileName,
            autoUnlockEnabled = autoUnlockSaved,
            createdAtMillis = System.currentTimeMillis()
        )
        _identities.value = listOf(entry) + _identities.value
        persistIndex()
        return entry
    }

    @Synchronized
    fun importRecipientCertificate(
        certBytes: ByteArray,
        customLabel: String? = null
    ): StoredRecipientCert {
        val cert = X509CertificateManager.parsePublicCertificate(certBytes)
        val info = X509CertificateManager.inspectCertificate(cert)

        val existing = _recipients.value.firstOrNull { it.sha256Fingerprint == info.sha256Fingerprint }
        if (existing != null) return existing

        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val cerFileName = "rec_$id.cer"
        File(recipientsDir, cerFileName).writeBytes(cert.encoded)

        val entry = StoredRecipientCert(
            id = id,
            label = customLabel?.trim()?.takeIf { it.isNotBlank() } ?: info.commonName,
            commonName = info.commonName,
            issuerDn = info.issuerDn,
            sha256Fingerprint = info.sha256Fingerprint,
            notAfterMillis = info.notAfterMillis,
            keyBitLength = info.keyBitLength,
            cerFileName = cerFileName,
            addedAtMillis = System.currentTimeMillis()
        )
        _recipients.value = listOf(entry) + _recipients.value
        persistIndex()
        return entry
    }

    fun loadRecipientX509(id: String): X509Certificate? {
        val rec = _recipients.value.firstOrNull { it.id == id } ?: return null
        val file = File(recipientsDir, rec.cerFileName)
        if (!file.exists()) return null
        return runCatching { X509CertificateManager.parsePublicCertificate(file.readBytes()) }.getOrNull()
    }

    fun loadIdentityPublicX509(id: String): X509Certificate? {
        val identity = _identities.value.firstOrNull { it.id == id } ?: return null
        val file = File(identitiesDir, identity.cerFileName)
        if (!file.exists()) return null
        return runCatching { X509CertificateManager.parsePublicCertificate(file.readBytes()) }.getOrNull()
    }

    fun getIdentityP12File(identity: StoredIdentityCert): File = File(identitiesDir, identity.p12FileName)

    fun getIdentityCerFile(identity: StoredIdentityCert): File = File(identitiesDir, identity.cerFileName)

    fun getStoredPassphrase(identityId: String): String? = passphraseVault.loadPassphrase(identityId)

    @Synchronized
    fun disableAutoUnlock(identityId: String) {
        passphraseVault.removePassphrase(identityId)
        updateIdentityAutoUnlock(identityId, false)
    }

    private fun updateIdentityAutoUnlock(identityId: String, enabled: Boolean) {
        _identities.value = _identities.value.map {
            if (it.id == identityId) it.copy(autoUnlockEnabled = enabled) else it
        }
        persistIndex()
    }

    @Synchronized
    fun deleteIdentity(identityId: String) {
        val target = _identities.value.firstOrNull { it.id == identityId } ?: return
        passphraseVault.removePassphrase(identityId)
        TempFileVault.secureDelete(File(identitiesDir, target.p12FileName))
        TempFileVault.secureDelete(File(identitiesDir, target.cerFileName))
        _identities.value = _identities.value.filterNot { it.id == identityId }
        persistIndex()
    }

    @Synchronized
    fun deleteRecipient(recipientId: String) {
        val target = _recipients.value.firstOrNull { it.id == recipientId } ?: return
        TempFileVault.secureDelete(File(recipientsDir, target.cerFileName))
        _recipients.value = _recipients.value.filterNot { it.id == recipientId }
        persistIndex()
    }

    /**
     * Stages an identity's public `.cer` file inside `cache/outgoing/` for safe read-only sharing to WeChat.
     */
    fun stagePublicCerForShare(identity: StoredIdentityCert): File {
        val safeName = identity.label
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(40)
            .ifBlank { "SealPDF_Cert" }
        val outDir = TempFileVault.outgoingDir(appContext)
        val outFile = File(outDir, "${safeName}_公钥证书.cer")
        getIdentityCerFile(identity).copyTo(outFile, overwrite = true)
        return outFile
    }

    private fun persistIndex() {
        val root = JSONObject()
        val idArr = JSONArray()
        _identities.value.forEach { item ->
            idArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("alias", item.alias)
                    put("commonName", item.commonName)
                    put("sha256Fingerprint", item.sha256Fingerprint)
                    put("notAfterMillis", item.notAfterMillis)
                    put("keyBitLength", item.keyBitLength)
                    put("p12FileName", item.p12FileName)
                    put("cerFileName", item.cerFileName)
                    put("autoUnlockEnabled", item.autoUnlockEnabled)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        val recArr = JSONArray()
        _recipients.value.forEach { item ->
            recArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("commonName", item.commonName)
                    put("issuerDn", item.issuerDn)
                    put("sha256Fingerprint", item.sha256Fingerprint)
                    put("notAfterMillis", item.notAfterMillis)
                    put("keyBitLength", item.keyBitLength)
                    put("cerFileName", item.cerFileName)
                    put("addedAtMillis", item.addedAtMillis)
                }
            )
        }
        root.put("identities", idArr)
        root.put("recipients", recArr)
        indexFile.writeText(root.toString(2))
    }
}
