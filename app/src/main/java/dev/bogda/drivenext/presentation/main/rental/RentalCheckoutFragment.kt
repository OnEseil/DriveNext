package dev.bogda.drivenext.presentation.main.rental

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.cars.Car
import dev.bogda.drivenext.data.rental.Booking
import dev.bogda.drivenext.databinding.FragmentRentalCheckoutBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

class RentalCheckoutFragment : Fragment(R.layout.fragment_rental_checkout) {
    private var startAt = 0L
    private var endAt = 0L
    private val zone get() = ZoneId.systemDefault()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val defaultStart = ZonedDateTime.now().truncatedTo(ChronoUnit.HOURS).plusHours(1)
        startAt = savedInstanceState?.getLong("start") ?: defaultStart.toInstant().toEpochMilli()
        endAt = savedInstanceState?.getLong("end") ?: defaultStart.plusDays(1).toInstant().toEpochMilli()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("start", startAt)
        outState.putLong("end", endAt)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRentalCheckoutBinding.bind(view)
        setupHeader(binding.header, R.string.rental_checkout)
        binding.retry.setOnClickListener { loadCar(binding) }
        loadCar(binding)
    }

    private fun loadCar(binding: FragmentRentalCheckoutBinding) {
        binding.progress.isVisible = true
        binding.errorGroup.isVisible = false
        viewLifecycleOwner.lifecycleScope.launch {
            val car = try {
                requireNotNull(appContainer.carRepository.getCar(requireArguments().getInt(CAR_ID)))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                binding.progress.isVisible = false
                binding.errorGroup.isVisible = true
                return@launch
            }
            binding.progress.isVisible = false
            binding.content.isVisible = true
            binding.continueButton.isVisible = true
            binding.car.show(car)
            binding.address.text = requireContext().carAddress(car)
            renderQuote(binding, car)
            binding.start.setOnClickListener {
                pickDateTime(startAt, System.currentTimeMillis()) { selected ->
                    startAt = selected
                    if (endAt <= startAt) endAt = atZone(startAt).plusDays(1).toInstant().toEpochMilli()
                    renderQuote(binding, car)
                }
            }
            binding.end.setOnClickListener {
                pickDateTime(endAt, startAt + 1L) { selected ->
                    endAt = selected
                    renderQuote(binding, car)
                }
            }
            binding.continueButton.setOnClickListener { book(binding, car) }
        }
    }

    private fun billableDays(): Int = ((endAt - startAt - 1) / DAY_MILLIS + 1).toInt()

    private fun renderQuote(binding: FragmentRentalCheckoutBinding, car: Car) {
        val days = billableDays()
        val rent = car.pricePerDay.toLong() * days
        val insurance = INSURANCE_PER_DAY * days
        binding.start.text = getString(R.string.rental_start_value, requireContext().rentalDate(startAt))
        binding.end.text = getString(R.string.rental_end_value, requireContext().rentalDate(endAt))
        binding.quote.removeAllViews()
        binding.quote.addRentalRow(R.string.rental_base_cost, formatRentalCost(rent, days))
        binding.quote.addRentalRow(R.string.rental_insurance, formatRentalCost(insurance, days))
        binding.totals.removeAllViews()
        binding.totals.addRentalRow(R.string.rental_total, getString(R.string.rental_money, rent + insurance))
        binding.totals.addRentalRow(R.string.rental_deposit, getString(R.string.rental_money, REFUNDABLE_DEPOSIT))
    }

    private fun book(binding: FragmentRentalCheckoutBinding, car: Car) {
        if (startAt < System.currentTimeMillis() || endAt <= startAt) {
            Snackbar.make(binding.root, R.string.rental_invalid_dates, Snackbar.LENGTH_LONG).show()
            return
        }
        binding.continueButton.isEnabled = false
        binding.start.isEnabled = false
        binding.end.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val profile = appContainer.appPreferences.currentData().profile
                val days = billableDays()
                rentalDatabase.rentals().addBooking(
                    Booking(
                        owner = requireNotNull(profile.rentalOwner),
                        car = car,
                        startAt = startAt,
                        endAt = endAt,
                        driver = profile.fullName,
                        license = profile.licenseNumber,
                        days = days,
                        rent = car.pricePerDay.toLong() * days,
                        insurance = INSURANCE_PER_DAY * days
                    )
                )
                findNavController().navigate(R.id.rental_to_success)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Snackbar.make(binding.root, R.string.rental_create_error, Snackbar.LENGTH_LONG).show()
                binding.continueButton.isEnabled = true
                binding.start.isEnabled = true
                binding.end.isEnabled = true
            }
        }
    }

    private fun atZone(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone)

    private fun pickDateTime(initial: Long, minimum: Long, onSelected: (Long) -> Unit) {
        val dateTime = atZone(maxOf(initial, minimum))
        val dayPicker = DatePickerDialog(requireContext(), { _, year, month, day ->
            TimePickerDialog(requireContext(), { _, hour, minute ->
                val selected = ZonedDateTime.of(year, month + 1, day, hour, minute, 0, 0, zone)
                    .toInstant().toEpochMilli()
                if (selected >= minimum) onSelected(selected) else {
                    view?.let { Snackbar.make(it, R.string.rental_invalid_dates, Snackbar.LENGTH_LONG).show() }
                }
            }, dateTime.hour, dateTime.minute, true).show()
        }, dateTime.year, dateTime.monthValue - 1, dateTime.dayOfMonth)
        dayPicker.datePicker.minDate = minimum
        dayPicker.show()
    }

    private companion object {
        const val DAY_MILLIS = 86_400_000L
    }
}
