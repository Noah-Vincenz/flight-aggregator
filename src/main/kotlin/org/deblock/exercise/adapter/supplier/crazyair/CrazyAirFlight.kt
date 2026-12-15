package org.deblock.exercise.adapter.supplier.crazyair

import org.deblock.exercise.domain.Flight
import java.math.BigDecimal
import java.time.LocalDateTime

data class CrazyAirFlight(
    val airline: String,
    val price: BigDecimal,
    val departureAirportCode: String,
    val destinationAirportCode: String,
    val departureDate: LocalDateTime,
    val arrivalDate: LocalDateTime,
) {
    fun toDomain() = Flight(
        airline = airline,
        supplier = CrazyAirClient.NAME,
        fare = price,
        departureAirportCode = departureAirportCode,
        destinationAirportCode = destinationAirportCode,
        departureDate = departureDate,
        arrivalDate = arrivalDate,
    )
}
