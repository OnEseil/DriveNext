package dev.bogda.drivenext.presentation.main.host

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentHostSuccessBinding

class HostSuccessFragment : Fragment(R.layout.fragment_host_success) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        FragmentHostSuccessBinding.bind(view).action.setOnClickListener {
            findNavController().popBackStack(R.id.home_fragment, false)
        }
    }
}
