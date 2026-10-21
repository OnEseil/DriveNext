package dev.bogda.drivenext.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val DATA_STORE_NAME = "app_data"
private const val LEGACY_PREFERENCES_NAME = "app_preferences"

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATA_STORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_PREFERENCES_NAME))
    }
)

class AppPreferences(context: Context) {
    private val dataStore = context.applicationContext.appDataStore

    val appData: Flow<StoredAppData> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            StoredAppData(
                isOnboardingCompleted = preferences[Keys.ONBOARDING_COMPLETED] ?: false,
                sessionToken = preferences[Keys.SESSION_TOKEN],
                profile = StoredUserProfile(
                    email = preferences[Keys.EMAIL].orEmpty(),
                    lastName = preferences[Keys.LAST_NAME].orEmpty(),
                    firstName = preferences[Keys.FIRST_NAME].orEmpty(),
                    middleName = preferences[Keys.MIDDLE_NAME].orEmpty(),
                    birthDate = preferences[Keys.BIRTH_DATE].orEmpty(),
                    gender = preferences[Keys.GENDER].orEmpty(),
                    authProvider = preferences[Keys.AUTH_PROVIDER].orEmpty(),
                    licenseNumber = preferences[Keys.LICENSE_NUMBER].orEmpty(),
                    issueDate = preferences[Keys.ISSUE_DATE].orEmpty(),
                    profilePhotoPath = preferences[Keys.PROFILE_PHOTO_PATH]
                )
            )
        }

    suspend fun currentData(): StoredAppData = appData.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun saveLoginSession(token: String, email: String?) {
        dataStore.edit { preferences ->
            preferences[Keys.SESSION_TOKEN] = token
            preferences[Keys.AUTH_PROVIDER] = AUTH_PROVIDER_PASSWORD
            if (!email.isNullOrBlank()) preferences[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun saveGoogleSession(
        token: String,
        email: String,
        firstName: String,
        lastName: String,
        profilePhotoPath: String?
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.SESSION_TOKEN] = token
            preferences[Keys.AUTH_PROVIDER] = AUTH_PROVIDER_GOOGLE
            preferences[Keys.EMAIL] = email.trim()
            preferences[Keys.FIRST_NAME] = firstName.trim()
            preferences[Keys.LAST_NAME] = lastName.trim()
            preferences.remove(Keys.MIDDLE_NAME)
            preferences.remove(Keys.BIRTH_DATE)
            preferences.remove(Keys.GENDER)
            preferences.remove(Keys.LICENSE_NUMBER)
            preferences.remove(Keys.ISSUE_DATE)
            if (profilePhotoPath == null) {
                preferences.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                preferences[Keys.PROFILE_PHOTO_PATH] = profilePhotoPath
            }
        }
    }

    suspend fun saveRegisteredUser(
        token: String,
        email: String,
        lastName: String,
        firstName: String,
        middleName: String,
        birthDate: String,
        gender: String,
        licenseNumber: String,
        issueDate: String,
        profilePhotoPath: String?
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.SESSION_TOKEN] = token
            preferences[Keys.AUTH_PROVIDER] = AUTH_PROVIDER_PASSWORD
            preferences[Keys.EMAIL] = email.trim()
            preferences[Keys.LAST_NAME] = lastName.trim()
            preferences[Keys.FIRST_NAME] = firstName.trim()
            preferences[Keys.MIDDLE_NAME] = middleName.trim()
            preferences[Keys.BIRTH_DATE] = birthDate
            preferences[Keys.GENDER] = gender
            preferences[Keys.LICENSE_NUMBER] = licenseNumber
            preferences[Keys.ISSUE_DATE] = issueDate
            if (profilePhotoPath == null) {
                preferences.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                preferences[Keys.PROFILE_PHOTO_PATH] = profilePhotoPath
            }
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.SESSION_TOKEN)
        }
    }

    suspend fun updateProfilePhotoPath(profilePhotoPath: String?) {
        dataStore.edit { preferences ->
            if (profilePhotoPath == null) {
                preferences.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                preferences[Keys.PROFILE_PHOTO_PATH] = profilePhotoPath
            }
        }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("is_onboarding_completed")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val EMAIL = stringPreferencesKey("email")
        val LAST_NAME = stringPreferencesKey("last_name")
        val FIRST_NAME = stringPreferencesKey("first_name")
        val MIDDLE_NAME = stringPreferencesKey("middle_name")
        val BIRTH_DATE = stringPreferencesKey("birth_date")
        val GENDER = stringPreferencesKey("gender")
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
        val LICENSE_NUMBER = stringPreferencesKey("license_number")
        val ISSUE_DATE = stringPreferencesKey("issue_date")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
    }

    private companion object {
        const val AUTH_PROVIDER_PASSWORD = "Пароль"
        const val AUTH_PROVIDER_GOOGLE = "Google"
    }
}

data class StoredAppData(
    val isOnboardingCompleted: Boolean,
    val sessionToken: String?,
    val profile: StoredUserProfile
)

data class StoredUserProfile(
    val email: String,
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val birthDate: String,
    val gender: String,
    val authProvider: String,
    val licenseNumber: String,
    val issueDate: String,
    val profilePhotoPath: String?
) {
    val fullName: String
        get() = listOf(lastName, firstName, middleName)
            .filter(String::isNotBlank)
            .joinToString(" ")
}
