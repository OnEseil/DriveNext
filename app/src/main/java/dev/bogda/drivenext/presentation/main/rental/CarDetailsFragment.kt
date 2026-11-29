package dev.bogda.drivenext.presentation.main.rental

import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.rental.FavoriteCar
import dev.bogda.drivenext.databinding.FragmentCarDetailsBinding
import dev.bogda.drivenext.extensions.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class CarDetailsFragment : Fragment(R.layout.fragment_car_details) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCarDetailsBinding.bind(view)
        setupHeader(binding.header, R.string.car_details)
        binding.retry.setOnClickListener { load(binding) }
        load(binding)
    }

    private fun load(binding: FragmentCarDetailsBinding) {
        binding.progress.isVisible = true
        binding.errorGroup.isVisible = false
        binding.content.isVisible = false
        binding.footer.isVisible = false
        binding.favorite.isVisible = false

        viewLifecycleOwner.lifecycleScope.launch {
            val id = requireArguments().getInt(CAR_ID)
            val car = try {
                requireNotNull(appContainer.carRepository.getCar(id))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                binding.progress.isVisible = false
                binding.errorGroup.isVisible = true
                return@launch
            }

            binding.name.text = car.fullName
            binding.address.text = requireContext().carAddress(car)
            binding.description.text = car.description?.takeIf(String::isNotBlank)
                ?: getString(R.string.rental_car_specs, car.transmission, car.fuel)
            binding.price.text = getString(R.string.rental_price_per_day, car.pricePerDay.toLong())
            binding.book.setOnClickListener {
                findNavController().navigate(R.id.rental_fragment, car.navigationArguments())
            }
            binding.progress.isVisible = false
            binding.content.isVisible = true
            binding.footer.isVisible = true
            val owner = appContainer.appPreferences.currentData().profile.rentalOwner
            val rentals = rentalDatabase.rentals()
            var favorite = try {
                owner != null && rentals.isFavorite(owner, id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Snackbar.make(binding.root, R.string.rental_favorite_error, Snackbar.LENGTH_LONG).show()
                return@launch
            }
            fun updateFavorite() {
                binding.favorite.setImageResource(
                    if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
                )
                val tint = if (favorite) R.color.dark_purple else R.color.text_heading
                binding.favorite.setColorFilter(ContextCompat.getColor(requireContext(), tint))
                binding.favorite.contentDescription = getString(
                    if (favorite) R.string.rental_remove_favorite else R.string.rental_add_favorite
                )
            }
            updateFavorite()
            binding.favorite.isVisible = true
            binding.favorite.setOnClickListener {
                binding.favorite.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        checkNotNull(owner)
                        if (favorite) rentals.removeFavorite(owner, id)
                        else rentals.addFavorite(FavoriteCar(owner, car))
                        favorite = !favorite
                        updateFavorite()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        Snackbar.make(binding.root, R.string.rental_favorite_error, Snackbar.LENGTH_LONG).show()
                    } finally {
                        binding.favorite.isEnabled = true
                    }
                }
            }
        }
    }
}
