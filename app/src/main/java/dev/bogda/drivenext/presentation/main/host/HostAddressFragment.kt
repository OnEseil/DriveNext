package dev.bogda.drivenext.presentation.main.host

import android.os.Bundle
import android.view.View
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentHostAddressBinding
import dev.bogda.drivenext.presentation.main.rental.setupHeader

class HostAddressFragment : Fragment(R.layout.fragment_host_address) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHostAddressBinding.bind(view)
        setupHeader(binding.header, R.string.host_add)
        binding.address.doAfterTextChanged {
            binding.action.isEnabled = !it.isNullOrBlank()
        }
        binding.action.setOnClickListener {
            val address = binding.address.text.toString().trim()
            val args = Bundle().apply { putString("address", address) }
            findNavController().navigate(R.id.host_form_fragment, args)
        }
    }
}
