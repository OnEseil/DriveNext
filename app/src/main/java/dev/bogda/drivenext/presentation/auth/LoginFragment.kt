package dev.bogda.drivenext.presentation.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.auth.InvalidCredentialsException
import dev.bogda.drivenext.data.local.UserAvatarStorage
import dev.bogda.drivenext.databinding.FragmentLoginBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.launch
import java.util.UUID

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var credentialManager: CredentialManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        credentialManager = CredentialManager.create(requireContext())

        binding.buttonLogin.isEnabled = false
        binding.buttonGoogle.isEnabled = true
        binding.editEmail.doAfterTextChanged {
            binding.layoutEmail.error = null
            updateLoginButton()
        }
        binding.editPassword.doAfterTextChanged {
            binding.layoutPassword.error = null
            updateLoginButton()
        }

        binding.buttonLogin.setOnClickListener {
            val email = binding.editEmail.text?.toString().orEmpty()
            if (!AuthValidators.isValidEmail(email)) {
                binding.layoutEmail.error = getString(R.string.error_email)
                return@setOnClickListener
            }
            completeLogin(
                email = email,
                password = binding.editPassword.text?.toString().orEmpty()
            )
        }
        binding.buttonGoogle.setOnClickListener { launchGoogleSignIn() }
        binding.buttonRegister.setOnClickListener {
            findNavController().navigate(R.id.login_to_registration_step_one)
        }
    }

    private fun updateLoginButton() {
        binding.buttonLogin.isEnabled =
            !binding.editEmail.text.isNullOrBlank() && !binding.editPassword.text.isNullOrBlank()
    }

    private fun completeLogin(email: String, password: String) {
        setAuthButtonsEnabled(false)
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { appContainer.authRepository.signIn(email, password) }
                .onSuccess { user ->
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
                        profilePhotoPath = null
                    )
                    findNavController().navigate(R.id.login_to_main)
                }
                .onFailure { error ->
                    restoreAuthButtons()
                    val message = if (error is InvalidCredentialsException) {
                        R.string.error_invalid_credentials
                    } else {
                        R.string.error_login
                    }
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                }
        }
    }

    private fun launchGoogleSignIn() {
        setAuthButtonsEnabled(false)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val googleOption = GetSignInWithGoogleOption.Builder(
                    getString(R.string.google_web_client_id)
                ).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build()
                val response = credentialManager.getCredential(
                    request = request,
                    context = requireActivity()
                )
                handleGoogleCredential(response)
            } catch (_: GetCredentialCancellationException) {
                restoreAuthButtons()
            } catch (_: NoCredentialException) {
                showGoogleSignInError()
            } catch (_: GetCredentialException) {
                showGoogleSignInError()
            }
        }
    }

    private suspend fun handleGoogleCredential(response: GetCredentialResponse) {
        val customCredential = response.credential as? CustomCredential
            ?: return showGoogleSignInError()
        if (customCredential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return showGoogleSignInError()
        }

        val googleCredential = try {
            GoogleIdTokenCredential.createFrom(customCredential.data)
        } catch (_: GoogleIdTokenParsingException) {
            return showGoogleSignInError()
        }

        val profilePhotoPath = UserAvatarStorage.download(
            context = requireContext().applicationContext,
            sourceUri = googleCredential.profilePictureUri
        )
        val firstName = googleCredential.givenName
            ?: googleCredential.displayName
            ?: ""
        appContainer.appPreferences.saveGoogleSession(
            token = UUID.randomUUID().toString(),
            email = googleCredential.id,
            firstName = firstName,
            lastName = googleCredential.familyName.orEmpty(),
            profilePhotoPath = profilePhotoPath
        )
        findNavController().navigate(R.id.login_to_main)
    }

    private fun showGoogleSignInError() {
        restoreAuthButtons()
        Snackbar.make(binding.root, R.string.error_google_login, Snackbar.LENGTH_LONG).show()
    }

    private fun restoreAuthButtons() {
        binding.buttonGoogle.isEnabled = true
        updateLoginButton()
    }

    private fun setAuthButtonsEnabled(enabled: Boolean) {
        binding.buttonGoogle.isEnabled = enabled
        binding.buttonLogin.isEnabled = enabled &&
            !binding.editEmail.text.isNullOrBlank() && !binding.editPassword.text.isNullOrBlank()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
