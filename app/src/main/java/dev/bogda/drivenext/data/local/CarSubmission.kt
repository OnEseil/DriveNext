package dev.bogda.drivenext.data.local

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException
import java.util.UUID

data class CarForm(
    val address: String,
    val year: String,
    val brand: String,
    val model: String,
    val transmission: String,
    val mileage: String,
    val description: String
) {
    val complete: Boolean
        get() = listOf(address, year, brand, model, transmission, mileage, description)
            .all { it.isNotBlank() }
}

class CarSubmission(cacheDir: File, filesDir: File, id: UUID) {
    private val draft = File(cacheDir, "car_drafts/$id")
    private val destination = File(filesDir, "car_submissions/$id")
    private val form = File(draft, "car.json")

    val photos: List<File>
        get() = draft.listFiles().orEmpty().filter { it.name.startsWith("photo_") }.sorted()

    fun submit(owner: String, car: CarForm) {
        require(owner.isNotBlank() && car.complete)
        draft.mkdirs()
        form.writeText(buildJsonObject {
            put("owner", owner)
            put("address", car.address.trim())
            put("year", car.year.trim())
            put("brand", car.brand.trim())
            put("model", car.model.trim())
            put("transmission", car.transmission)
            put("mileage", car.mileage.trim())
            put("description", car.description.trim())
        }.toString())
    }

    // Only a successfully read image becomes part of the application.
    fun addPhoto(write: (File) -> Unit) {
        val index = photos.size
        check(index < MAX_PHOTOS && form.isFile)
        val temp = File.createTempFile("pending_", ".tmp", draft)
        try {
            write(temp)
            if (temp.length() == 0L || !temp.renameTo(File(draft, "photo_$index"))) {
                throw IOException("Could not save photo")
            }
        } finally {
            temp.delete()
        }
    }

    fun finish() {
        check(form.isFile && photos.size in 1..MAX_PHOTOS)
        destination.parentFile!!.mkdirs()
        if (!draft.renameTo(destination)) throw IOException("Could not save car")
    }

    fun discard() {
        draft.deleteRecursively()
    }

    companion object {
        const val MAX_PHOTOS = 5
    }
}
