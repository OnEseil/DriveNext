package dev.bogda.drivenext.presentation.auth

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AuthValidators {
    private val emailRegex = Regex(
        pattern = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.(com|ru)$",
        option = RegexOption.IGNORE_CASE
    )

    fun isValidEmail(value: String): Boolean = emailRegex.matches(value.trim())

    fun isValidPassword(value: String): Boolean = value.length >= MINIMUM_PASSWORD_LENGTH

    fun isValidPastOrPresentDate(value: String, pattern: String): Boolean {
        val formatter = SimpleDateFormat(pattern, Locale.getDefault()).apply {
            isLenient = false
        }
        val parsed = runCatching { formatter.parse(value) }.getOrNull() ?: return false
        val endOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.time
        return !parsed.after(endOfToday)
    }

    private const val MINIMUM_PASSWORD_LENGTH = 6
}
