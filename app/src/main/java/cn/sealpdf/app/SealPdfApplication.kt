package cn.sealpdf.app

import android.app.Application
import cn.sealpdf.app.core.crypto.CertificateVault
import cn.sealpdf.app.core.crypto.SecurityProviderBootstrap
import cn.sealpdf.app.core.pdf.TempFileVault
import cn.sealpdf.app.data.SecurityPreferences
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class SealPdfApplication : Application() {

    lateinit var securityPreferences: SecurityPreferences
        private set

    lateinit var certificateVault: CertificateVault
        private set

    override fun onCreate() {
        super.onCreate()
        SecurityProviderBootstrap.ensureInitialized()
        PDFBoxResourceLoader.init(applicationContext)
        securityPreferences = SecurityPreferences(this)
        certificateVault = CertificateVault(this)

        // Clean stale temporary files left from any prior session
        if (securityPreferences.settings.value.autoCleanOnStartup) {
            TempFileVault.purgeAllTempFiles(this)
        } else {
            TempFileVault.purgeNonOutgoing(this)
        }
    }
}
