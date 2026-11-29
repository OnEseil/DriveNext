package dev.bogda.drivenext.data.cars

interface CarRepository {
    suspend fun getCars(): List<Car>
    suspend fun getCar(id: Int): Car? = getCars().firstOrNull { it.id == id }
    suspend fun searchCars(query: String): List<Car>
}
