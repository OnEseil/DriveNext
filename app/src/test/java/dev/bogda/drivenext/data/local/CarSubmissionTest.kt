package dev.bogda.drivenext.data.local

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.util.UUID

class CarSubmissionTest {
    @get:Rule val folder = TemporaryFolder()
    private val id = UUID.randomUUID()
    private val submission by lazy { CarSubmission(folder.root, folder.root, id) }
    private val form = CarForm("Адрес", "2022", "Kia", "Rio", "Автоматическая", "0", "Седан")

    @Test fun requiresAllFieldsAndAtLeastOnePhoto() {
        assertTrue(form.complete)
        assertFalse(form.copy(address = "  ").complete)
        assertFalse(form.copy(transmission = "").complete)
        assertFalse(form.copy(description = " ").complete)
        submission.submit("owner", form)
        assertThrows(IllegalStateException::class.java) { submission.finish() }
    }

    @Test fun incompletePhotosDoNotCountAndLimitIsShared() {
        submission.submit("owner", form)
        assertThrows(IOException::class.java) { submission.addPhoto { } }
        assertTrue(submission.photos.isEmpty())
        repeat(5) { number -> submission.addPhoto { it.writeText("image$number") } }
        assertThrows(IllegalStateException::class.java) { submission.addPhoto { it.writeText("6") } }
        assertEquals(5, submission.photos.size)
    }

    @Test fun editingFormPreservesPhotosAndCompletedSubmissionSurvivesCleanup() {
        submission.submit("owner", form)
        submission.addPhoto { it.writeText("image") }
        submission.submit("owner", form.copy(brand = "BMW"))
        submission.finish()
        submission.discard()
        val saved = folder.root.resolve("car_submissions/$id")
        assertTrue(saved.resolve("car.json").readText().contains("BMW"))
        assertEquals("image", saved.resolve("photo_0").readText())
    }
}
