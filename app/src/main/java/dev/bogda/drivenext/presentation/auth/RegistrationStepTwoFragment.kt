package dev.bogda.drivenext.presentation.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentRegistrationStepTwoBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegistrationStepTwoFragment : Fragment() {
    private var _binding: FragmentRegistrationStepTwoBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val registration: RegistrationViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentRegistrationStepTwoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.editLastName.setText(registration.lastName)
        binding.editFirstName.setText(registration.firstName)
        binding.editMiddleName.setText(registration.middleName)
        binding.editBirthDate.setText(registration.birthDate)
        when (registration.gender) {
            Gender.MALE -> binding.radioMale.isChecked = true
            Gender.FEMALE -> binding.radioFemale.isChecked = true
            null -> Unit
        }

        binding.editLastName.doAfterTextChanged {
            registration.lastName = it?.toString().orEmpty()
            updateNextButton()
        }
        binding.editFirstName.doAfterTextChanged {
            registration.firstName = it?.toString().orEmpty()
            updateNextButton()
        }
        binding.editMiddleName.doAfterTextChanged {
            registration.middleName = it?.toString().orEmpty()
        }
        binding.radioGender.setOnCheckedChangeListener { _, checkedId ->
            registration.gender = when (checkedId) {
                R.id.radioMale -> Gender.MALE
                R.id.radioFemale -> Gender.FEMALE
                else -> null
            }
            updateNextButton()
        }

        val openDatePicker = View.OnClickListener { showBirthDatePicker() }
        binding.editBirthDate.setOnClickListener(openDatePicker)
        binding.layoutBirthDate.setStartIconOnClickListener { showBirthDatePicker() }
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonNext.setOnClickListener { validateAndContinue() }
        updateNextButton()
    }

    private fun showBirthDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTheme(R.style.ThemeOverlay_DriveNext_MaterialCalendar)
            .setTitleText(R.string.birth_date_label)
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            registration.birthDate = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
                .format(Date(millis))
            binding.editBirthDate.setText(registration.birthDate)
            binding.layoutBirthDate.error = null
            updateNextButton()
        }
        picker.show(parentFragmentManager, "birth_date_picker")
    }

    private fun updateNextButton() {
        binding.buttonNext.isEnabled = registration.lastName.isNotBlank() &&
            registration.firstName.isNotBlank() && registration.birthDate.isNotBlank() &&
            registration.gender != null
    }

    private fun validateAndContinue() {
        if (registration.lastName.isBlank() || registration.firstName.isBlank() ||
            registration.birthDate.isBlank() || registration.gender == null
        ) {
            Snackbar.make(binding.root, R.string.error_required_fields, Snackbar.LENGTH_LONG).show()
            return
        }
        if (!AuthValidators.isValidPastOrPresentDate(registration.birthDate, "MM/dd/yyyy")) {
            binding.layoutBirthDate.error = getString(R.string.error_birth_date)
            return
        }
        findNavController().navigate(R.id.registration_step_two_to_step_three)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
