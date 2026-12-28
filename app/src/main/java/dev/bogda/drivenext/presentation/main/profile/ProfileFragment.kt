package dev.bogda.drivenext.presentation.main.profile

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.local.UserAvatarStorage
import dev.bogda.drivenext.databinding.FragmentProfileBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.showProfileImage
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var credentialManager: CredentialManager
    private var pendingCameraUri: Uri? = null
    private var pendingCameraFile: File? = null

    private val pickAvatar = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) saveAvatar(uri)
    }

    private val takeAvatarPhoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val temporaryFile = pendingCameraFile
        if (success && uri != null) {
            saveAvatar(uri, temporaryFile)
        } else {
            temporaryFile?.delete()
        }
        pendingCameraUri = null
        pendingCameraFile = null
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        credentialManager = CredentialManager.create(requireContext())
        binding.avatarContainer.setOnClickListener { showPhotoSourceDialog() }
        binding.buttonLogout.setOnClickListener { logout() }
        val currentDate = LocalDate.now()
        val joinedMonth = resources.getStringArray(R.array.profile_joined_months)[
            currentDate.monthValue - 1
        ]
        binding.joined.text = getString(R.string.profile_joined, joinedMonth, currentDate.year)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                appContainer.appPreferences.appData.collect { data ->
                    val profile = data.profile
                    binding.profileName.text = profile.fullName.ifBlank {
                        getString(R.string.profile_fallback_name)
                    }
                    binding.profileEmail.text = profile.email.ifBlank { "—" }
                    binding.profileGender.text = displayGender(profile.gender)
                    binding.profileProvider.text = profile.authProvider.ifBlank {
                        getString(R.string.provider_not_set)
                    }
                    binding.avatar.showProfileImage(profile.profilePhotoPath)
                }
            }
        }
    }

    private fun showPhotoSourceDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.photo_source_title)
            .setItems(
                arrayOf(
                    getString(R.string.photo_source_gallery),
                    getString(R.string.photo_source_camera)
                )
            ) { _, selected ->
                if (selected == 0) {
                    pickAvatar.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    openCamera()
                }
            }
            .show()
    }

    private fun displayGender(gender: String): String = when {
        gender.equals("male", ignoreCase = true) -> getString(R.string.gender_male)
        gender.equals("female", ignoreCase = true) -> getString(R.string.gender_female)
        gender.isBlank() -> getString(R.string.gender_not_set)
        else -> gender
    }

    private fun openCamera() {
        runCatching {
            val photoDirectory = File(requireContext().filesDir, PROFILE_CAMERA_DIRECTORY).apply {
                mkdirs()
            }
            val photoFile = File.createTempFile("profile_", ".jpg", photoDirectory)
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile
            )
            photoFile to uri
        }.onSuccess { (file, uri) ->
            pendingCameraFile = file
            pendingCameraUri = uri
            takeAvatarPhoto.launch(uri)
        }.onFailure {
            Snackbar.make(binding.root, R.string.error_camera, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun saveAvatar(uri: Uri, temporaryFile: File? = null) {
        viewLifecycleOwner.lifecycleScope.launch {
            val path = UserAvatarStorage.copyFromUri(
                requireContext().applicationContext,
                uri
            )
            if (path != null) {
                appContainer.appPreferences.updateProfilePhotoPath(path)
            }
            temporaryFile?.delete()
        }
    }

    private fun logout() {
        binding.buttonLogout.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {
                // Локальная сессия всё равно должна быть завершена.
            }
            try {
                appContainer.authRepository.signOut()
            } catch (_: Exception) {
                // Для локального Google-входа активной Supabase-сессии может не быть.
            }
            appContainer.appPreferences.clearSession()
            requireActivity().findNavController(R.id.nav_host_fragment_container)
                .navigate(R.id.main_to_login)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val PROFILE_CAMERA_DIRECTORY = "profile_camera"
    }
}
