package cn.sealpdf.app.core.crypto

import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Provider
import java.security.Security

/**
 * Ensures the full BouncyCastle cryptographic provider is installed.
 *
 * Android bundles a stripped-down legacy provider named "BC" that lacks full
 * AES-256 (ISO 32000-2 R=6) / CMS algorithms needed by PdfBox-Android.
 * We replace it cleanly once at process startup so both Android runtimes (API 26-35+)
 * and JVM unit tests resolve identical cryptographic primitives.
 */
object SecurityProviderBootstrap {

    @Volatile
    private var initialized = false

    @Synchronized
    fun ensureInitialized() {
        if (initialized) return
        val existing: Provider? = Security.getProvider(BouncyCastleProvider.PROVIDER_NAME)
        val isFullBc = existing != null && existing.javaClass == BouncyCastleProvider::class.java
        if (!isFullBc) {
            if (existing != null) {
                Security.removeProvider(BouncyCastleProvider.PROVIDER_NAME)
            }
            // Insert at position 1 so PDFBox / JCA resolves full AES-256 & SHA-384/512
            Security.insertProviderAt(BouncyCastleProvider(), 1)
        }
        initialized = true
    }
}
