package dev.bogda.drivenext.presentation.splash

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentSplashBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class SplashFragment : Fragment() {
    private var _binding: FragmentSplashBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            delay(2.seconds)
            val storedData = appContainer.appPreferences.currentData()

            if (!appContainer.networkMonitor.hasInternet) {
                findNavController().navigate(R.id.splash_to_no_connection)
            } else if (storedData.sessionToken != null) {
                findNavController().navigate(R.id.splash_to_main)
            } else if (!storedData.isOnboardingCompleted) {
                findNavController().navigate(R.id.splash_to_onboarding)
            } else {
                findNavController().navigate(R.id.splash_to_auth)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
