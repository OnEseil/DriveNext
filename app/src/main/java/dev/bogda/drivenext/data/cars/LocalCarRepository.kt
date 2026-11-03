package dev.bogda.drivenext.data.cars

import kotlinx.coroutines.delay

class LocalCarRepository(
    private val loadingDelayMillis: Long = 550L
) : CarRepository {
    private val cars = List(6) { index ->
        Car(
            id = index + 1,
            model = "S 500 Sedan",
            brand = "Mercedes-Benz",
            pricePerDay = 2500,
            transmission = "А/Т",
            fuel = "Бензин"
        )
    }

    override suspend fun getCars(): List<Car> {
        delay(loadingDelayMillis)
        return cars
    }

    override suspend fun searchCars(query: String): List<Car> {
        delay(loadingDelayMillis)
        val normalizedQuery = query.trim().lowercase()
        if (normalizedQuery.isEmpty()) return cars
        return cars.filter { car ->
            car.model.lowercase().contains(normalizedQuery) ||
                car.brand.lowercase().contains(normalizedQuery)
        }
    }
}
