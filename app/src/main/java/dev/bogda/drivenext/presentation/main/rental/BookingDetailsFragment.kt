package dev.bogda.drivenext.presentation.main.rental

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.rental.Booking
import dev.bogda.drivenext.databinding.FragmentBookingDetailsBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class BookingDetailsFragment : Fragment(R.layout.fragment_booking_details) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentBookingDetailsBinding.bind(view)
        setupHeader(binding.header, R.string.rental_booking)
        val id = requireArguments().getLong(BOOKING_ID)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val owner = appContainer.appPreferences.currentData().profile.rentalOwner
                if (owner == null) {
                    renderMissing(binding)
                    return@repeatOnLifecycle
                }
                rentalDatabase.rentals().booking(owner, id)
                    .catch { renderMissing(binding) }
                    .collect { booking ->
                        if (booking == null) renderMissing(binding) else renderBooking(binding, booking)
                    }
            }
        }
    }

    private fun renderMissing(binding: FragmentBookingDetailsBinding) {
        binding.progress.isVisible = false
        binding.content.isVisible = false
        binding.cancel.isVisible = false
        binding.message.isVisible = true
    }

    private fun renderBooking(binding: FragmentBookingDetailsBinding, booking: Booking) {
        val context = requireContext()
        val active = booking.isActive(System.currentTimeMillis())
        binding.progress.isVisible = false
        binding.content.isVisible = true
        binding.message.isVisible = false
        binding.cancel.isVisible = active
        binding.header.title.text = getString(R.string.rental_booking_number, booking.id)
        binding.car.show(booking.car)
        binding.info.removeAllViews()
        binding.info.addRentalRow(R.string.rental_address, context.carAddress(booking.car))
        binding.info.addRentalRow(R.string.rental_start, context.rentalDate(booking.startAt))
        binding.info.addRentalRow(R.string.rental_end, context.rentalDate(booking.endAt))
        val missing = getString(R.string.rental_value_unknown)
        binding.info.addRentalRow(R.string.rental_driver, booking.driver.ifBlank { missing })
        binding.info.addRentalRow(R.string.rental_license, booking.license.ifBlank { missing })
        val status = when {
            booking.cancelledAt != null -> R.string.rental_status_cancelled
            active -> R.string.rental_status_approved
            else -> R.string.rental_status_finished
        }
        binding.info.addRentalRow(R.string.rental_status, getString(status))
        binding.quote.removeAllViews()
        binding.quote.addRentalRow(
            R.string.rental_base_cost, formatRentalCost(booking.rent, booking.days)
        )
        binding.quote.addRentalRow(
            R.string.rental_insurance, formatRentalCost(booking.insurance, booking.days)
        )
        binding.quote.addRentalRow(R.string.rental_total, getString(R.string.rental_money, booking.total))
        binding.cancel.setOnClickListener { cancelBooking(binding, booking) }
    }

    private fun cancelBooking(binding: FragmentBookingDetailsBinding, booking: Booking) {
        binding.cancel.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                rentalDatabase.rentals().cancelBooking(booking.owner, booking.id, System.currentTimeMillis())
                findNavController().navigateUp()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Snackbar.make(binding.root, R.string.rental_cancel_error, Snackbar.LENGTH_LONG).show()
                binding.cancel.isEnabled = true
            }
        }
    }
}
