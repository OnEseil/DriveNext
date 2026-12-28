package dev.bogda.drivenext.presentation.main.host

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.local.CarForm
import dev.bogda.drivenext.databinding.FragmentHostFormBinding
import dev.bogda.drivenext.extensions.appContainer
import dev.bogda.drivenext.presentation.main.rental.rentalOwner
import dev.bogda.drivenext.presentation.main.rental.setupHeader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HostFormFragment : Fragment(R.layout.fragment_host_form) {
    private val host by navGraphViewModels<HostViewModel>(R.id.host_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHostFormBinding.bind(view)
        setupHeader(binding.header, R.string.host_add)
        val options = resources.getStringArray(R.array.host_transmissions)
        binding.transmission.adapter = object : ArrayAdapter<String>(
            requireContext(), R.layout.item_host_transmission, options
        ) {
            override fun isEnabled(position: Int) = position != 0
            override fun areAllItemsEnabled() = false

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = super.getDropDownView(position, convertView, parent) as TextView
                row.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
                row.isEnabled = isEnabled(position)
                row.alpha = if (row.isEnabled) 1f else 0.6f
                return row
            }
        }

        fun form() = with(binding) {
            CarForm(
                address = requireArguments().getString("address").orEmpty(),
                year = year.text.toString(),
                brand = brand.text.toString(),
                model = model.text.toString(),
                transmission = if (transmission.selectedItemPosition > 0) transmission.selectedItem.toString() else "",
                mileage = mileage.text.toString(),
                description = description.text.toString()
            )
        }

        var saving = false
        fun validate() {
            binding.action.isEnabled = !saving && form().complete
        }
        with(binding) {
            listOf(year, brand, model, mileage, description).forEach {
                it.doAfterTextChanged { validate() }
            }
            transmission.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, v: View?, pos: Int, id: Long) = validate()
                override fun onNothingSelected(parent: AdapterView<*>) = validate()
            }
        }
        binding.action.setOnClickListener {
            val car = form()
            saving = true
            validate()
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val owner = requireNotNull(appContainer.appPreferences.currentData().profile.rentalOwner)
                    val submission = host.submission
                    withContext(Dispatchers.IO) { submission.submit(owner, car) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    saving = false
                    validate()
                    Snackbar.make(view, R.string.host_save_error, Snackbar.LENGTH_LONG).show()
                    return@launch
                }
                findNavController().navigate(R.id.host_photos_fragment)
            }
        }
    }
}
