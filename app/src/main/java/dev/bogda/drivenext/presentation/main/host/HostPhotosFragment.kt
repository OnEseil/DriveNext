package dev.bogda.drivenext.presentation.main.host

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.core.view.isInvisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.local.CarSubmission.Companion.MAX_PHOTOS
import dev.bogda.drivenext.databinding.FragmentHostPhotosBinding
import dev.bogda.drivenext.presentation.main.rental.setupHeader
import kotlinx.coroutines.launch

class HostPhotosFragment : Fragment(R.layout.fragment_host_photos) {
    private val host by navGraphViewModels<HostViewModel>(R.id.host_graph)
    private val gallery = registerForActivityResult(PickMultipleVisualMedia(MAX_PHOTOS)) {
        host.addImages(it)
    }
    private val lastPhoto = registerForActivityResult(PickVisualMedia()) {
        host.addImages(listOfNotNull(it))
    }
    private val camera = registerForActivityResult(TakePicture()) { host.cameraResult(it) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHostPhotosBinding.bind(view)
        setupHeader(binding.header, R.string.host_photos)
        binding.action.setOnClickListener { host.finish() }
        val slots = with(binding) { listOf(first, second, third, fourth, fifth) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                host.photos.collect { state ->
                    if (state.finished) {
                        findNavController().navigate(R.id.host_to_success)
                        return@collect
                    }
                    binding.action.isEnabled = !state.busy && state.images.isNotEmpty()
                    slots.forEachIndexed { index, slot ->
                        val add = index == state.images.size
                        slot.isInvisible = index > state.images.size
                        slot.isEnabled = add && !state.busy
                        if (add) {
                            slot.setBackgroundResource(R.drawable.bg_host_input)
                            slot.scaleType = ImageView.ScaleType.CENTER
                            slot.setImageResource(R.drawable.ic_upload)
                            slot.contentDescription = getString(R.string.upload_photo)
                            slot.setOnClickListener { chooseSource(MAX_PHOTOS - index) }
                        } else {
                            slot.background = null
                            slot.scaleType = ImageView.ScaleType.CENTER_CROP
                            slot.setImageBitmap(state.images.getOrNull(index))
                            slot.contentDescription = null
                            slot.setOnClickListener(null)
                            slot.isClickable = false
                        }
                    }
                    state.error?.let {
                        Snackbar.make(view, it, Snackbar.LENGTH_LONG).show()
                        host.dismissPrompt()
                    }
                    if (state.offerNext) {
                        host.dismissPrompt()
                        MaterialAlertDialogBuilder(requireContext())
                            .setMessage(R.string.host_more)
                            .setPositiveButton(R.string.host_take) { _, _ -> takePhoto() }
                            .setNegativeButton(R.string.host_done, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun chooseSource(remaining: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.photo_source_title)
            .setItems(arrayOf(getString(R.string.photo_source_gallery), getString(R.string.photo_source_camera))) { _, index ->
                if (index == 1) takePhoto() else openGallery(remaining)
            }
            .show()
    }

    private fun openGallery(remaining: Int) {
        try {
            if (remaining == 1) {
                lastPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            } else {
                gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly, maxItems = remaining))
            }
        } catch (_: Exception) {
            Snackbar.make(requireView(), R.string.host_photo_error, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun takePhoto() {
        try {
            camera.launch(host.prepareCamera())
        } catch (_: Exception) {
            host.cameraResult(false)
            Snackbar.make(requireView(), R.string.error_camera, Snackbar.LENGTH_LONG).show()
        }
    }
}
