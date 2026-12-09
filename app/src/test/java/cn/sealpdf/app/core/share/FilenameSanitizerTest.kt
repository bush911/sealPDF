package cn.sealpdf.app.core.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilenameSanitizerTest {

    @Test
    fun buildsCleanSuffixedFilenameByDefault() {
        assertEquals("体检报告_已加密.pdf", FilenameSanitizer.buildOutputFilename("体检报告.pdf", obfuscate = false))
        assertEquals("体检报告_已加密.pdf", FilenameSanitizer.buildOutputFilename("体检报告_已加密.pdf", obfuscate = false))
    }

    @Test
    fun obfuscatedNameDoesNotLeakOriginalName() {
        val result = FilenameSanitizer.buildOutputFilename("张三机密合同_2026.pdf", obfuscate = true)
        assertTrue("Expected DOC_YYYYMMDD_XXXX.pdf, got $result", result.matches(Regex("^DOC_\\d{8}_[A-Z2-9]{4}\\.pdf$")))
        assertFalse(result.contains("张三"))
        assertFalse(result.contains("合同"))
    }

    @Test
    fun customNameStripsIllegalPathCharacters() {
        val result = FilenameSanitizer.buildOutputFilename(
            originalName = "orig.pdf",
            obfuscate = false,
            customName = "报告:/\\*?\"<>|最终版"
        )
        assertFalse(result.contains('/'))
        assertFalse(result.contains('\\'))
        assertTrue(result.endsWith(".pdf"))
    }
}
