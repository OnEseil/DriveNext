package dev.bogda.drivenext.presentation.no_connection

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentNoConnectionBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.launch

class NoConnectionFragment : Fragment() {
    private var _binding: FragmentNoConnectionBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNoConnectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.retryButton.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                if (!appContainer.networkMonitor.hasInternet) return@launch
                val storedData = appContainer.appPreferences.currentData()
                val destination = when {
                    storedData.sessionToken != null -> R.id.no_connection_to_main
                    storedData.isOnboardingCompleted -> R.id.no_connection_to_auth
                    else -> R.id.no_connection_to_onboarding
                }
                findNavController().navigate(destination)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
