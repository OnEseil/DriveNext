package dev.bogda.drivenext.presentation.main.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentSettingsBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.showProfileImage
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.profileRow.setOnClickListener {
            findNavController().navigate(R.id.settings_to_profile)
        }
        binding.settingsList.adapter = SettingsMenuAdapter(
            listOf(
                SettingsMenuItem(
                    R.string.settings_bookings,
                    R.drawable.ic_nav_bookmark,
                    onClick = { findNavController().navigate(R.id.bookings_fragment) }
                ),
                SettingsMenuItem(R.string.settings_theme, R.drawable.ic_theme),
                SettingsMenuItem(R.string.settings_notifications, R.drawable.ic_notifications),
                SettingsMenuItem(
                    R.string.settings_connect_car,
                    R.drawable.ic_car_simple,
                    showDividerAfter = true,
                    onClick = { findNavController().navigate(R.id.settings_to_connect_car) }
                ),
                SettingsMenuItem(R.string.settings_help, R.drawable.ic_help),
                SettingsMenuItem(R.string.settings_invite, R.drawable.ic_mail)
            )
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                appContainer.appPreferences.appData.collect { data ->
                    val name = data.profile.fullName.ifBlank {
                        getString(R.string.profile_fallback_name)
                    }
                    binding.profileName.text = name
                    binding.profileEmail.text = data.profile.email.ifBlank { "—" }
                    binding.avatar.showProfileImage(data.profile.profilePhotoPath)
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.settingsList.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
