package dev.bogda.drivenext.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException

class SupabaseAuthRepository(
    private val supabase: SupabaseClient
) {
    suspend fun signIn(email: String, password: String): AuthenticatedUser {
        try {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            throw mapAuthError(error)
        }
        val session = requireNotNull(supabase.auth.currentSessionOrNull())
        val userId = requireNotNull(session.user?.id)
        return loadProfile(
            userId = userId,
            fallbackEmail = session.user?.email ?: email,
            accessToken = session.accessToken
        )
    }

    suspend fun signUp(registration: RemoteRegistration): AuthenticatedUser {
        val normalizedEmail = registration.email.trim()
        var session = supabase.auth.currentSessionOrNull()
            ?.takeIf { it.user?.email.equals(normalizedEmail, ignoreCase = true) }

        if (session == null) {
            try {
                supabase.auth.signUpWith(Email) {
                    email = normalizedEmail
                    password = registration.password
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                throw mapAuthError(error)
            }
            session = supabase.auth.currentSessionOrNull()
                ?: throw EmailConfirmationRequiredException()
        }
        val userId = requireNotNull(session.user?.id)
        val profile = buildJsonObject {
            put("id", userId)
            put("email", normalizedEmail)
            put("first_name", registration.firstName.trim())
            put("last_name", registration.lastName.trim())
            put("middle_name", registration.middleName.trim())
            put("birth_date", toIsoDate(registration.birthDate, BIRTH_DATE_FORMAT))
            put("gender", registration.gender)
            put("driver_license_number", registration.licenseNumber.trim())
            put("license_issue_date", toIsoDate(registration.issueDate, ISSUE_DATE_FORMAT))
        }
        try {
            supabase.from(PROFILES_TABLE).upsert(profile)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            throw SupabaseConnectionException(error)
        }
        return AuthenticatedUser(
            token = session.accessToken,
            email = normalizedEmail,
            lastName = registration.lastName.trim(),
            firstName = registration.firstName.trim(),
            middleName = registration.middleName.trim(),
            birthDate = registration.birthDate,
            gender = registration.gender,
            licenseNumber = registration.licenseNumber.trim(),
            issueDate = registration.issueDate
        )
    }

    suspend fun signOut() {
        if (supabase.auth.currentSessionOrNull() != null) {
            supabase.auth.signOut()
        }
    }

    private suspend fun loadProfile(
        userId: String,
        fallbackEmail: String,
        accessToken: String
    ): AuthenticatedUser {
        val profile = supabase.from(PROFILES_TABLE)
            .select {
                filter { eq("id", userId) }
            }
            .decodeList<JsonObject>()
            .firstOrNull()

        return AuthenticatedUser(
            token = accessToken,
            email = profile.string("email").ifBlank { fallbackEmail },
            lastName = profile.string("last_name"),
            firstName = profile.string("first_name"),
            middleName = profile.string("middle_name"),
            birthDate = fromIsoDate(profile.string("birth_date"), BIRTH_DATE_FORMAT),
            gender = profile.string("gender"),
            licenseNumber = profile.string("driver_license_number"),
            issueDate = fromIsoDate(profile.string("license_issue_date"), ISSUE_DATE_FORMAT)
        )
    }

    private fun JsonObject?.string(key: String): String =
        this?.get(key)?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun toIsoDate(value: String, pattern: String): String =
        LocalDate.parse(value, DateTimeFormatter.ofPattern(pattern)).toString()

    private fun fromIsoDate(value: String, pattern: String): String =
        if (value.isBlank()) "" else LocalDate.parse(value)
            .format(DateTimeFormatter.ofPattern(pattern))

    private fun mapAuthError(error: Throwable): RuntimeException {
        val details = generateSequence(error as Throwable?) { it.cause }
            .mapNotNull(Throwable::message)
            .joinToString(" ")
            .lowercase()
        return when {
            "weak_password" in details || "at least 6 characters" in details ->
                WeakPasswordException(error)
            "invalid_credentials" in details || "invalid login credentials" in details ->
                InvalidCredentialsException(error)
            "user_already_exists" in details || "user already registered" in details ->
                UserAlreadyRegisteredException(error)
            else -> SupabaseConnectionException(error)
        }
    }

    private companion object {
        const val PROFILES_TABLE = "profiles"
        const val BIRTH_DATE_FORMAT = "MM/dd/yyyy"
        const val ISSUE_DATE_FORMAT = "dd/MM/yyyy"
    }
}

data class RemoteRegistration(
    val email: String,
    val password: String,
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val birthDate: String,
    val gender: String,
    val licenseNumber: String,
    val issueDate: String
)

data class AuthenticatedUser(
    val token: String,
    val email: String,
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val birthDate: String,
    val gender: String,
    val licenseNumber: String,
    val issueDate: String
)

class EmailConfirmationRequiredException : IllegalStateException()
class WeakPasswordException(cause: Throwable? = null) : IllegalArgumentException(cause)
class InvalidCredentialsException(cause: Throwable? = null) : IllegalArgumentException(cause)
class UserAlreadyRegisteredException(cause: Throwable? = null) : IllegalStateException(cause)
class SupabaseConnectionException(cause: Throwable? = null) : IllegalStateException(cause)
