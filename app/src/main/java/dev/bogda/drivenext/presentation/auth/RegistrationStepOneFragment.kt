package dev.bogda.drivenext.presentation.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentRegistrationStepOneBinding

class RegistrationStepOneFragment : Fragment() {
    private var _binding: FragmentRegistrationStepOneBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val registration: RegistrationViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentRegistrationStepOneBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.editEmail.setText(registration.email)
        binding.editPassword.setText(registration.password)
        binding.editRepeatPassword.setText(registration.repeatedPassword)
        binding.checkTerms.isChecked = registration.termsAccepted

        binding.editEmail.doAfterTextChanged {
            registration.email = it?.toString().orEmpty()
            binding.layoutEmail.error = null
        }
        binding.editPassword.doAfterTextChanged {
            registration.password = it?.toString().orEmpty()
            binding.layoutPassword.error = null
        }
        binding.editRepeatPassword.doAfterTextChanged {
            registration.repeatedPassword = it?.toString().orEmpty()
            binding.layoutRepeatPassword.error = null
        }
        binding.checkTerms.setOnCheckedChangeListener { _, checked ->
            registration.termsAccepted = checked
        }

        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonNext.setOnClickListener { validateAndContinue() }
    }

    private fun validateAndContinue() {
        var valid = true
        if (!AuthValidators.isValidEmail(registration.email)) {
            binding.layoutEmail.error = getString(R.string.error_email)
            valid = false
        }
        if (!AuthValidators.isValidPassword(registration.password)) {
            binding.layoutPassword.error = getString(R.string.error_password_length)
            valid = false
        }
        if (registration.repeatedPassword != registration.password) {
            binding.layoutRepeatPassword.error = getString(R.string.error_password_mismatch)
            valid = false
        }
        if (!registration.termsAccepted) {
            Snackbar.make(binding.root, R.string.error_terms, Snackbar.LENGTH_LONG).show()
            valid = false
        }
        if (valid) {
            findNavController().navigate(R.id.registration_step_one_to_step_two)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
