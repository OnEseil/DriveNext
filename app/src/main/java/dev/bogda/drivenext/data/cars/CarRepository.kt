package dev.bogda.drivenext.data.cars

interface CarRepository {
    suspend fun getCars(): List<Car>
    suspend fun searchCars(query: String): List<Car>
}
