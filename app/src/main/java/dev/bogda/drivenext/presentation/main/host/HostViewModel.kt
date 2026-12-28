package dev.bogda.drivenext.presentation.main.host

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.local.CarSubmission
import dev.bogda.drivenext.data.local.CarSubmission.Companion.MAX_PHOTOS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class PhotoState(
    val images: List<Bitmap> = emptyList(),
    val busy: Boolean = false,
    val offerNext: Boolean = false,
    val error: Int? = null,
    val finished: Boolean = false
)

class HostViewModel(private val app: Application, private val saved: SavedStateHandle) :
    AndroidViewModel(app) {
    private val id = saved.get<UUID>("id") ?: UUID.randomUUID().also { saved["id"] = it }
    val submission = CarSubmission(app.cacheDir, app.filesDir, id)
    private val state = MutableStateFlow(PhotoState())
    private val photoLock = Mutex()
    val photos = state.asStateFlow()

    init {
        // Restore thumbnails after Android recreates the process during image selection.
        if (submission.photos.isNotEmpty()) {
            runOperation(R.string.host_photo_error) {
                PhotoState(images = submission.photos.map(::preview))
            }
        }
    }

    private fun preview(file: File): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            decoder.setTargetSampleSize((largest + 1079) / 1080)
        }

    fun prepareCamera(): Uri {
        val dir = File(app.cacheDir, "car_camera").apply { mkdirs() }
        val file = File.createTempFile("car_", ".jpg", dir)
        saved["camera"] = file
        return FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
    }

    fun cameraResult(success: Boolean) {
        val file = saved.remove<File>("camera") ?: return
        if (success) addImages(listOf(Uri.fromFile(file)), file) else file.delete()
    }

    fun addImages(uris: List<Uri>, camera: File? = null) {
        if (uris.isEmpty()) return
        runOperation(R.string.host_photo_error) {
            val images = state.value.images.toMutableList()
            var error: Int? = null
            try {
                for (uri in uris.take(MAX_PHOTOS - images.size)) {
                    try {
                        var thumbnail: Bitmap? = null
                        submission.addPhoto { file ->
                            requireNotNull(app.contentResolver.openInputStream(uri)).use { input ->
                                file.outputStream().use { output -> input.copyTo(output) }
                            }
                            thumbnail = preview(file)
                        }
                        images.add(requireNotNull(thumbnail))
                    } catch (_: Exception) {
                        error = R.string.host_photo_error
                        break
                    }
                }
            } finally {
                camera?.delete()
            }
            PhotoState(
                images = images,
                offerNext = camera != null && error == null && images.size < MAX_PHOTOS,
                error = error
            )
        }
    }

    fun dismissPrompt() {
        state.value = state.value.copy(offerNext = false, error = null)
    }

    fun finish() {
        runOperation(R.string.host_save_error) {
            submission.finish()
            PhotoState(finished = true)
        }
    }

    private fun runOperation(error: Int, block: () -> PhotoState) {
        viewModelScope.launch {
            // A picker result can arrive while saved thumbnails are still loading.
            photoLock.withLock {
                if (state.value.finished) return@launch
                state.value = state.value.copy(busy = true)
                state.value = try {
                    withContext(Dispatchers.IO) { block() }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    state.value.copy(busy = false, error = error)
                }
            }
        }
    }

    override fun onCleared() {
        saved.get<File>("camera")?.delete()
        submission.discard()
    }
}
