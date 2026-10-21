package dev.bogda.drivenext.presentation.auth

import android.net.Uri
import androidx.lifecycle.ViewModel

class RegistrationViewModel : ViewModel() {
    var email: String = ""
    var password: String = ""
    var repeatedPassword: String = ""
    var termsAccepted: Boolean = false

    var lastName: String = ""
    var firstName: String = ""
    var middleName: String = ""
    var birthDate: String = ""
    var gender: Gender? = null

    var licenseNumber: String = ""
    var issueDate: String = ""
    var profilePhotoUri: Uri? = null
    var licensePhotoUri: Uri? = null
    var passportPhotoUri: Uri? = null
}

enum class Gender {
    MALE,
    FEMALE
}
