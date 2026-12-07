package org.deblock.exercise.adapter.web

import org.deblock.exercise.domain.Flight
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime

data class FlightResponse(
    val airline: String,
    val supplier: String,
    val fare: BigDecimal,
    val departureAirportCode: String,
    val destinationAirportCode: String,
    val departureDate: LocalDateTime,
    val arrivalDate: LocalDateTime,
) {
    companion object {
        fun from(flight: Flight) = FlightResponse(
            airline = flight.airline,
            supplier = flight.supplier,
            fare = flight.fare.setScale(2, RoundingMode.HALF_UP),
            departureAirportCode = flight.departureAirportCode,
            destinationAirportCode = flight.destinationAirportCode,
            departureDate = flight.departureDate,
            arrivalDate = flight.arrivalDate,
        )
    }
}
