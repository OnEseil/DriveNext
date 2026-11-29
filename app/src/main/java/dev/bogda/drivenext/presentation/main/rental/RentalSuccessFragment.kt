package dev.bogda.drivenext.presentation.main.rental

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentRentalSuccessBinding

class RentalSuccessFragment : Fragment(R.layout.fragment_rental_success) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRentalSuccessBinding.bind(view)
        setupHeader(binding.header, R.string.rental_success_title, back = false)
        binding.home.setOnClickListener {
            findNavController().popBackStack(R.id.home_fragment, false)
        }
        binding.bookings.setOnClickListener {
            findNavController().navigate(R.id.bookings_fragment, null, navOptions {
                popUpTo(R.id.home_fragment)
            })
        }
    }
}
