package dev.bogda.drivenext.data.cars

data class Car(
    val id: Int,
    val model: String,
    val brand: String,
    val pricePerDay: Int,
    val transmission: String,
    val fuel: String
)
