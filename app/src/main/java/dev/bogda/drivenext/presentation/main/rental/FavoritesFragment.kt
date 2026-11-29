package dev.bogda.drivenext.presentation.main.rental

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentFavoritesBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.home.CarAdapter
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class FavoritesFragment : Fragment(R.layout.fragment_favorites) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentFavoritesBinding.bind(view)
        setupHeader(binding.header, R.string.rental_favorites, back = false)
        val adapter = CarAdapter(
            onBook = { findNavController().navigate(R.id.rental_fragment, it.navigationArguments()) },
            onDetails = { findNavController().navigate(R.id.details_fragment, it.navigationArguments()) }
        )
        binding.list.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val owner = appContainer.appPreferences.currentData().profile.rentalOwner
                if (owner == null) {
                    binding.message.isVisible = true
                    return@repeatOnLifecycle
                }
                rentalDatabase.rentals().favorites(owner)
                    .catch {
                        binding.message.setText(R.string.rental_load_error)
                        binding.message.isVisible = true
                    }
                    .collect { favorites ->
                        adapter.submitList(favorites.map { it.car })
                        binding.message.setText(R.string.rental_empty_favorites)
                        binding.message.isVisible = favorites.isEmpty()
                    }
            }
        }
    }
}
