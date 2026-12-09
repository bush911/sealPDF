package cn.sealpdf.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestNoInternetTest {

    @Test
    fun androidManifestDeclaresZeroNetworkAndZeroStoragePermissions() {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        val manifestFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate AndroidManifest.xml from ${File(".").absolutePath}")

        val doc = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(manifestFile)

        // Parse actual XML elements (ignoring comments) to guarantee zero <uses-permission> tags
        val usesPermissions = doc.getElementsByTagName("uses-permission")
        assertEquals("Manifest must declare ZERO uses-permission elements", 0, usesPermissions.length)

        val usesPermSdk23 = doc.getElementsByTagName("uses-permission-sdk-23")
        assertEquals("Manifest must declare ZERO uses-permission-sdk-23 elements", 0, usesPermSdk23.length)

        val appNodes = doc.getElementsByTagName("application")
        assertTrue(appNodes.length == 1)
        val allowBackupAttr = appNodes.item(0).attributes.getNamedItem("android:allowBackup")?.nodeValue
        assertEquals("Manifest must explicitly disable cloud backup", "false", allowBackupAttr)
    }
}
