package dev.bogda.drivenext.data.cars

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCarRepositoryTest {
    private val repository = LocalCarRepository(loadingDelayMillis = 0L)

    @Test
    fun searchCars_matchesBrandIgnoringCase() = runBlocking {
        val result = repository.searchCars("mErCeDeS")

        assertEquals(6, result.size)
    }

    @Test
    fun searchCars_returnsEmptyListForUnknownCar() = runBlocking {
        val result = repository.searchCars("Toyota")

        assertTrue(result.isEmpty())
    }
}
