package app.swiss.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class PasswordGeneratorTest {

    @Test
    fun respectsLengthEnabledSetsAndDisabledSets() {
        val gen = PasswordGenerator(Random(42L))
        val opts = PasswordOptions(length = 16, upper = true, lower = true, digits = true, symbols = false)
        val pw = gen.generate(opts)

        assertEquals(16, pw.length)
        assertTrue(pw.any { it in PasswordGenerator.UPPER })
        assertTrue(pw.any { it in PasswordGenerator.LOWER })
        assertTrue(pw.any { it in PasswordGenerator.DIGITS })
        assertFalse(pw.any { it in PasswordGenerator.SYMBOLS })
        assertEquals(PasswordStrength.STRONG, gen.strength(opts))
    }
}
