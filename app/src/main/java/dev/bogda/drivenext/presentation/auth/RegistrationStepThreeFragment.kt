package dev.bogda.drivenext.presentation.auth

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.auth.EmailConfirmationRequiredException
import dev.bogda.drivenext.data.auth.RemoteRegistration
import dev.bogda.drivenext.data.auth.UserAlreadyRegisteredException
import dev.bogda.drivenext.data.auth.WeakPasswordException
import dev.bogda.drivenext.data.local.UserAvatarStorage
import dev.bogda.drivenext.databinding.FragmentRegistrationStepThreeBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegistrationStepThreeFragment : Fragment() {
    private var _binding: FragmentRegistrationStepThreeBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val registration: RegistrationViewModel by activityViewModels()

    private var activeTarget: PhotoTarget = PhotoTarget.PROFILE
    private var pendingPhotoUri: Uri? = null

    private val pickOneImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) savePhoto(activeTarget, uri)
    }

    private val takeOnePhoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) pendingPhotoUri?.let { savePhoto(activeTarget, it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentRegistrationStepThreeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.editLicenseNumber.setText(registration.licenseNumber)
        binding.editIssueDate.setText(registration.issueDate)
        binding.editLicenseNumber.doAfterTextChanged {
            registration.licenseNumber = it?.toString().orEmpty()
            binding.layoutLicenseNumber.error = null
            updateNextButton()
        }

        binding.profilePhotoContainer.setOnClickListener { choosePhoto(PhotoTarget.PROFILE) }
        binding.buttonLicensePhoto.setOnClickListener { choosePhoto(PhotoTarget.LICENSE) }
        binding.buttonPassportPhoto.setOnClickListener { choosePhoto(PhotoTarget.PASSPORT) }
        binding.editIssueDate.setOnClickListener { showIssueDatePicker() }
        binding.layoutIssueDate.setStartIconOnClickListener { showIssueDatePicker() }
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonNext.setOnClickListener { validateAndContinue() }

        renderPhotos()
        updateNextButton()
    }

    private fun choosePhoto(target: PhotoTarget) {
        activeTarget = target
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.photo_source_title)
            .setItems(
                arrayOf(
                    getString(R.string.photo_source_gallery),
                    getString(R.string.photo_source_camera)
                )
            ) { _, index ->
                if (index == 0) {
                    pickOneImage.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    openCamera()
                }
            }
            .show()
    }

    private fun openCamera() {
        runCatching {
            val photoDirectory = File(requireContext().filesDir, "registration_photos").apply {
                mkdirs()
            }
            val photoFile = File.createTempFile("registration_", ".jpg", photoDirectory)
            FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile
            )
        }.onSuccess { uri ->
            pendingPhotoUri = uri
            takeOnePhoto.launch(uri)
        }.onFailure {
            Snackbar.make(binding.root, R.string.error_camera, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun savePhoto(target: PhotoTarget, uri: Uri) {
        when (target) {
            PhotoTarget.PROFILE -> registration.profilePhotoUri = uri
            PhotoTarget.LICENSE -> registration.licensePhotoUri = uri
            PhotoTarget.PASSPORT -> registration.passportPhotoUri = uri
        }
        renderPhotos()
        updateNextButton()
    }

    private fun renderPhotos() {
        registration.profilePhotoUri?.let(binding.imageProfile::setImageURI)
        binding.buttonLicensePhoto.setText(
            if (registration.licensePhotoUri == null) R.string.upload_photo else R.string.photo_uploaded
        )
        binding.buttonPassportPhoto.setText(
            if (registration.passportPhotoUri == null) R.string.upload_photo else R.string.photo_uploaded
        )
    }

    private fun showIssueDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTheme(R.style.ThemeOverlay_DriveNext_MaterialCalendar)
            .setTitleText(R.string.issue_date_label)
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            registration.issueDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(Date(millis))
            binding.editIssueDate.setText(registration.issueDate)
            binding.layoutIssueDate.error = null
            updateNextButton()
        }
        picker.show(parentFragmentManager, "issue_date_picker")
    }

    private fun updateNextButton() {
        binding.buttonNext.isEnabled = registration.licenseNumber.length == LICENSE_NUMBER_LENGTH &&
            registration.issueDate.isNotBlank() && registration.licensePhotoUri != null &&
            registration.passportPhotoUri != null
    }

    private fun validateAndContinue() {
        if (registration.licenseNumber.isBlank() || registration.issueDate.isBlank()) {
            Snackbar.make(binding.root, R.string.error_required_fields, Snackbar.LENGTH_LONG).show()
            return
        }
        if (registration.licenseNumber.length != LICENSE_NUMBER_LENGTH) {
            binding.layoutLicenseNumber.error = getString(R.string.error_license_number)
            return
        }
        if (!AuthValidators.isValidPastOrPresentDate(registration.issueDate, "dd/MM/yyyy")) {
            binding.layoutIssueDate.error = getString(R.string.error_issue_date)
            return
        }
        if (registration.licensePhotoUri == null || registration.passportPhotoUri == null) {
            Snackbar.make(binding.root, R.string.error_required_photos, Snackbar.LENGTH_LONG).show()
            return
        }

        registerUser()
    }

    private fun registerUser() {
        binding.buttonNext.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val profilePhotoPath = UserAvatarStorage.copyFromUri(
                context = requireContext().applicationContext,
                sourceUri = registration.profilePhotoUri
            )
            runCatching {
                appContainer.authRepository.signUp(
                    RemoteRegistration(
                        email = registration.email,
                        password = registration.password,
                        lastName = registration.lastName,
                        firstName = registration.firstName,
                        middleName = registration.middleName,
                        birthDate = registration.birthDate,
                        gender = registration.gender?.name.orEmpty(),
                        licenseNumber = registration.licenseNumber,
                        issueDate = registration.issueDate
                    )
                )
            }.onSuccess { user ->
                appContainer.appPreferences.saveRegisteredUser(
                    token = user.token,
                    email = user.email,
                    lastName = user.lastName,
                    firstName = user.firstName,
                    middleName = user.middleName,
                    birthDate = user.birthDate,
                    gender = user.gender,
                    licenseNumber = user.licenseNumber,
                    issueDate = user.issueDate,
                    profilePhotoPath = profilePhotoPath
                )
                findNavController().navigate(R.id.registration_step_three_to_success)
            }.onFailure { error ->
                val message = when (error) {
                    is EmailConfirmationRequiredException ->
                        R.string.error_email_confirmation_required
                    is WeakPasswordException -> R.string.error_password_length
                    is UserAlreadyRegisteredException -> R.string.error_user_already_registered
                    else -> R.string.error_registration_server
                }
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                updateNextButton()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private enum class PhotoTarget { PROFILE, LICENSE, PASSPORT }

    private companion object {
        const val LICENSE_NUMBER_LENGTH = 10
    }
}
