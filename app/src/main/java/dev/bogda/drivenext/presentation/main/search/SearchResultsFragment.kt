package dev.bogda.drivenext.presentation.main.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentSearchResultsBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.home.CarAdapter
import dev.bogda.drivenext.presentation.main.rental.navigationArguments
import kotlinx.coroutines.launch

class SearchResultsFragment : Fragment() {
    private var _binding: FragmentSearchResultsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var carAdapter: CarAdapter
    private val query get() = requireArguments().getString("query").orEmpty()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentSearchResultsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        carAdapter = CarAdapter(
            onBook = { findNavController().navigate(R.id.search_results_to_rental, it.navigationArguments()) },
            onDetails = { findNavController().navigate(R.id.search_results_to_details, it.navigationArguments()) }
        )
        binding.carList.adapter = carAdapter
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonRetry.setOnClickListener { loadResults() }
        loadResults()
    }

    private fun loadResults() {
        renderLoading()
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { appContainer.carRepository.searchCars(query) }
                .onSuccess { cars ->
                    if (cars.isEmpty()) {
                        renderError(R.string.error_search)
                    } else {
                        carAdapter.submitList(cars)
                        binding.progress.isVisible = false
                        binding.carList.isVisible = true
                    }
                }
                .onFailure { renderError(R.string.error_search) }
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
