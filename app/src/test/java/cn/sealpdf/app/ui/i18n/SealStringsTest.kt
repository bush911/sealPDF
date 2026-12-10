package cn.sealpdf.app.ui.i18n

import cn.sealpdf.app.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SealStringsTest {

    @Test
    fun resolvesChineseAndEnglishExplicitlyAndBySystemLocale() {
        assertTrue(SealStrings.resolve(AppLanguage.ZH, Locale.US).isChinese)
        assertFalse(SealStrings.resolve(AppLanguage.EN, Locale.SIMPLIFIED_CHINESE).isChinese)

        assertTrue(SealStrings.resolve(AppLanguage.SYSTEM, Locale.SIMPLIFIED_CHINESE).isChinese)
        assertFalse(SealStrings.resolve(AppLanguage.SYSTEM, Locale.US).isChinese)
    }

    @Test
    fun bothLocalesExposeGpl3LicenseBadgeAndNonEmptyCoreLabels() {
        assertEquals("GPL-3.0", ZhSealStrings.aboutLicenseBadge)
        assertEquals("GPL-3.0", EnSealStrings.aboutLicenseBadge)
        assertTrue(ZhSealStrings.homeHeroTitle.isNotBlank())
        assertTrue(EnSealStrings.homeHeroTitle.isNotBlank())
        assertTrue(EnSealStrings.guideStep1Body.isNotBlank())
    }
}
