package dev.bogda.drivenext.presentation.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorsTest {

    @Test
    fun email_acceptsOnlyRequiredDomains() {
        assertTrue(AuthValidators.isValidEmail("user@example.com"))
        assertTrue(AuthValidators.isValidEmail("user@example.ru"))
        assertFalse(AuthValidators.isValidEmail("user@example.org"))
        assertFalse(AuthValidators.isValidEmail("incorrect-email"))
    }

    @Test
    fun password_requiresAtLeastSixCharacters() {
        assertFalse(AuthValidators.isValidPassword("12345"))
        assertTrue(AuthValidators.isValidPassword("123456"))
    }

    @Test
    fun birthDateUsesMonthDayYearFormat() {
        assertTrue(AuthValidators.isValidPastOrPresentDate("01/31/2024", "MM/dd/yyyy"))
        assertFalse(AuthValidators.isValidPastOrPresentDate("31/01/2024", "MM/dd/yyyy"))
    }

    @Test
    fun issueDateUsesDayMonthYearFormat() {
        assertTrue(AuthValidators.isValidPastOrPresentDate("31/01/2024", "dd/MM/yyyy"))
        assertFalse(AuthValidators.isValidPastOrPresentDate("31/13/2024", "dd/MM/yyyy"))
    }
}
