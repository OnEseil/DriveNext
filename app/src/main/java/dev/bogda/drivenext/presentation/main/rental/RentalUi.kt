package dev.bogda.drivenext.presentation.main.rental

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.cars.Car
import dev.bogda.drivenext.data.local.StoredUserProfile
import dev.bogda.drivenext.data.rental.Booking
import dev.bogda.drivenext.data.rental.RentalDatabase
import dev.bogda.drivenext.databinding.ItemRentalRowBinding
import dev.bogda.drivenext.databinding.ViewFlowHeaderBinding
import dev.bogda.drivenext.databinding.ViewRentalCarBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal const val CAR_ID = "carId"
internal const val BOOKING_ID = "bookingId"
internal const val INSURANCE_PER_DAY = 300L
internal const val REFUNDABLE_DEPOSIT = 15_000L

internal fun Car.navigationArguments(): Bundle = Bundle().apply { putInt(CAR_ID, this@navigationArguments.id) }

internal val Fragment.rentalDatabase get() = RentalDatabase.getInstance(requireContext())

internal val StoredUserProfile.rentalOwner: String?
    get() = email.trim().takeIf { it.isNotEmpty() }
        ?.let { "$authProvider:${it.lowercase(Locale.ROOT)}" }

internal fun Fragment.setupHeader(header: ViewFlowHeaderBinding, @StringRes title: Int, back: Boolean = true) {
    header.title.setText(title)
    header.back.isVisible = back
    header.back.setOnClickListener { findNavController().navigateUp() }
}

internal fun ViewRentalCarBinding.show(car: Car) {
    model.text = car.model
    brand.text = car.brand
    price.text = root.context.getString(R.string.rental_price_per_day, car.pricePerDay.toLong())
}

internal fun LinearLayout.addRentalRow(@StringRes label: Int, value: String): ItemRentalRowBinding =
    ItemRentalRowBinding.inflate(LayoutInflater.from(context), this, true).apply {
        this.label.setText(label)
        this.value.text = value
    }

internal fun Context.rentalDate(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("HH:mm, d MMMM yyyy", Locale.forLanguageTag("ru"))
        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(epochMillis))

internal fun Context.carAddress(car: Car): String =
    car.address?.takeIf(String::isNotBlank) ?: getString(R.string.rental_address_unknown)

internal fun Fragment.formatRentalCost(amount: Long, days: Int): String =
    resources.getQuantityString(R.plurals.rental_cost_days, days, amount, days)

internal fun Booking.isActive(now: Long): Boolean = cancelledAt == null && endAt > now
