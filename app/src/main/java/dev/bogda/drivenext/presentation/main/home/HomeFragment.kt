package dev.bogda.drivenext.presentation.main.home

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AutoCompleteTextView
import androidx.appcompat.widget.SearchView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentHomeBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.rental.navigationArguments
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var carAdapter: CarAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        carAdapter = CarAdapter(
            onBook = { findNavController().navigate(R.id.home_to_rental, it.navigationArguments()) },
            onDetails = { findNavController().navigate(R.id.home_to_details, it.navigationArguments()) }
        )
        binding.carList.adapter = carAdapter
        binding.searchView.setIconifiedByDefault(false)
        binding.searchView.isIconified = false
        binding.searchView.queryHint = getString(R.string.home_search_hint)
        binding.searchView.findViewById<View>(androidx.appcompat.R.id.search_plate)
            .setBackgroundColor(Color.TRANSPARENT)
        val searchText = binding.searchView.findViewById<AutoCompleteTextView>(
            androidx.appcompat.R.id.search_src_text
        )
        styleSearchText(searchText)
        searchText.post { styleSearchText(searchText) }
        binding.buttonRetry.setOnClickListener { loadCars() }
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val searchQuery = query?.trim().orEmpty()
                if (searchQuery.isNotEmpty()) {
                    binding.searchView.clearFocus()
                    val arguments = Bundle().apply { putString("query", searchQuery) }
                    findNavController().navigate(
                        R.id.home_to_search_loading,
                        arguments
                    )
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean = true
        })
        loadCars()
    }

    private fun styleSearchText(searchText: AutoCompleteTextView) {
        searchText.alpha = 1f
        searchText.setTextColor(requireContext().getColor(R.color.text_heading))
        searchText.setHintTextColor(requireContext().getColor(R.color.text_secondary))
        searchText.textSize = 16f
        val montserrat = ResourcesCompat.getFont(requireContext(), R.font.montserrat)
        searchText.typeface = Typeface.create(montserrat, Typeface.BOLD)
    }

    private fun loadCars() {
        renderLoading()
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { appContainer.carRepository.getCars() }
                .onSuccess { cars ->
                    carAdapter.submitList(cars)
                    binding.progress.isVisible = false
                    binding.carList.isVisible = true
                }
                .onFailure {
                    renderError(R.string.error_cars_loading)
                }
        }
    }

    private fun renderLoading() {
        binding.progress.isVisible = true
        binding.carList.isVisible = false
        binding.errorGroup.isVisible = false
    }

    private fun renderError(messageRes: Int) {
        binding.progress.isVisible = false
        binding.carList.isVisible = false
        binding.errorGroup.isVisible = true
        binding.errorText.setText(messageRes)
    }

    override fun onDestroyView() {
        binding.carList.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
