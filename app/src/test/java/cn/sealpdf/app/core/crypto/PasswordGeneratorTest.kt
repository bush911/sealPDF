package cn.sealpdf.app.core.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {

    @Test
    fun readableGroupsPresetProducesFormattedHighEntropyPassword() {
        val pwd = PasswordGenerator.generate(PasswordPreset.READABLE_GROUPS)
        assertTrue("Expected XXXX-XXXX-XXXX pattern, got $pwd", pwd.matches(Regex("^[A-Za-z2-9]{4}-[A-Za-z2-9]{4}-[A-Za-z2-9]{4}$")))
        assertFalse(pwd.contains('0'))
        assertFalse(pwd.contains('O'))
        assertFalse(pwd.contains('l'))
        assertFalse(pwd.contains('I'))
        assertFalse(pwd.contains('1'))

        val strength = PasswordGenerator.evaluateStrength(pwd)
        assertTrue(
            "Readable group password should be STRONG or EXCELLENT, was ${strength.level}",
            strength.level == PasswordStrengthLevel.STRONG || strength.level == PasswordStrengthLevel.EXCELLENT
        )
    }

    @Test
    fun alphanumericAndSymbolPresetsMeetMinimumLengthAndStrength() {
        val alpha = PasswordGenerator.generate(PasswordPreset.ALPHANUMERIC)
        assertEquals(14, alpha.length)
        assertEquals(PasswordStrengthLevel.EXCELLENT, PasswordGenerator.evaluateStrength(alpha).level)

        val sym = PasswordGenerator.generate(PasswordPreset.FULL_SYMBOL)
        assertEquals(16, sym.length)
        assertEquals(PasswordStrengthLevel.EXCELLENT, PasswordGenerator.evaluateStrength(sym).level)

        val owner1 = PasswordGenerator.generateInternalOwnerPassword()
        val owner2 = PasswordGenerator.generateInternalOwnerPassword()
        assertEquals(32, owner1.length)
        assertNotEquals(owner1, owner2)
    }

    @Test
    fun weakPasswordsAreFlaggedCorrectly() {
        assertEquals(PasswordStrengthLevel.EMPTY, PasswordGenerator.evaluateStrength("").level)
        assertEquals(PasswordStrengthLevel.WEAK, PasswordGenerator.evaluateStrength("123456").level)
        assertEquals(PasswordStrengthLevel.WEAK, PasswordGenerator.evaluateStrength("aaaaaa").level)
    }
}
