package dev.bogda.drivenext.presentation.main.rental

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.rental.Booking
import dev.bogda.drivenext.databinding.FragmentBookingsBinding
import dev.bogda.drivenext.databinding.ItemBookingBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class BookingsFragment : Fragment(R.layout.fragment_bookings) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentBookingsBinding.bind(view)
        setupHeader(binding.header, R.string.settings_bookings)
        val adapter = BookingListAdapter { booking ->
            findNavController().navigate(
                R.id.bookings_to_booking_details,
                Bundle().apply { putLong(BOOKING_ID, booking.id) }
            )
        }
        binding.list.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val owner = appContainer.appPreferences.currentData().profile.rentalOwner
                if (owner == null) {
                    binding.message.isVisible = true
                    return@repeatOnLifecycle
                }
                rentalDatabase.rentals().bookings(owner)
                    .catch {
                        binding.message.setText(R.string.rental_load_error)
                        binding.message.isVisible = true
                    }
                    .collect { bookings ->
                        val now = System.currentTimeMillis()
                        val entries = bookings.map { Entry(it, it.isActive(now)) }
                        adapter.submitList(entries.sortedByDescending { it.active })
                        binding.message.setText(R.string.rental_empty_bookings)
                        binding.message.isVisible = bookings.isEmpty()
                    }
            }
        }
    }

    private data class Entry(val booking: Booking, val active: Boolean)

    private class BookingListAdapter(
        private val onOpen: (Booking) -> Unit
    ) : ListAdapter<Entry, BookingListAdapter.Holder>(object : DiffUtil.ItemCallback<Entry>() {
        override fun areItemsTheSame(oldItem: Entry, newItem: Entry) =
            oldItem.booking.id == newItem.booking.id

        override fun areContentsTheSame(oldItem: Entry, newItem: Entry) = oldItem == newItem
    }) {
        class Holder(val binding: ItemBookingBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val (booking, active) = getItem(position)
            val binding = holder.binding
            val context = binding.root.context
            binding.name.text = booking.car.fullName
            binding.status.text = when {
                booking.cancelledAt != null -> context.getString(
                    R.string.rental_list_cancelled, context.rentalDate(booking.cancelledAt)
                )
                active -> context.getString(R.string.rental_start_value, context.rentalDate(booking.startAt))
                else -> context.getString(R.string.rental_list_finished, context.rentalDate(booking.endAt))
            }
            binding.root.setOnClickListener(if (active) View.OnClickListener { onOpen(booking) } else null)
            binding.root.isClickable = active
            binding.root.isFocusable = active
        }
    }
}
