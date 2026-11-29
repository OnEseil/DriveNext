package dev.bogda.drivenext.data.cars

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class SupabaseCarRepository(
    private val supabase: SupabaseClient
) : CarRepository {
    override suspend fun getCars(): List<Car> = loadAvailableCars()

    override suspend fun getCar(id: Int): Car? =
        supabase.from(CARS_TABLE)
            .select { filter { eq("id", id) } }
            .decodeList<JsonObject>()
            .firstOrNull()
            ?.let(::toCar)

    override suspend fun searchCars(query: String): List<Car> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return loadAvailableCars()
        return supabase.from(CARS_TABLE)
            .select {
                filter {
                    eq("is_available", true)
                    or {
                        ilike("brand", "%$normalizedQuery%")
                        ilike("model", "%$normalizedQuery%")
                    }
                }
            }
            .decodeList<JsonObject>()
            .map(::toCar)
    }

    private suspend fun loadAvailableCars(): List<Car> =
        supabase.from(CARS_TABLE)
            .select {
                filter { eq("is_available", true) }
            }
            .decodeList<JsonObject>()
            .map(::toCar)

    private fun toCar(row: JsonObject): Car = Car(
        id = row["id"]?.jsonPrimitive?.intOrNull ?: 0,
        model = row["model"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        brand = row["brand"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        pricePerDay = row["price_per_day"]?.jsonPrimitive?.doubleOrNull?.toInt() ?: 0,
        transmission = row["transmission"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        fuel = row["fuel_type"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        address = row["address"]?.jsonPrimitive?.contentOrNull,
        description = row["description"]?.jsonPrimitive?.contentOrNull
    )

    private companion object {
        const val CARS_TABLE = "cars"
    }
}
