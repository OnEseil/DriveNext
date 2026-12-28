package dev.bogda.drivenext.presentation.main.host

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentHostIntroBinding
import dev.bogda.drivenext.presentation.main.rental.setupHeader

class HostIntroFragment : Fragment(R.layout.fragment_host_intro) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHostIntroBinding.bind(view)
        setupHeader(binding.header, R.string.host_title)
        binding.action.setOnClickListener {
            findNavController().navigate(R.id.host_address_fragment)
        }
    }
}
