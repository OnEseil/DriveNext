package dev.bogda.drivenext.presentation.main.search

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchLoadingFragment : Fragment(R.layout.fragment_search_loading) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val query = requireArguments().getString("query").orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            delay(900)
            val arguments = Bundle().apply { putString("query", query) }
            findNavController().navigate(
                R.id.search_loading_to_results,
                arguments
            )
        }
    }
}
