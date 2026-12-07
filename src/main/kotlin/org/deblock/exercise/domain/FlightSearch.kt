package org.deblock.exercise.domain

import java.time.LocalDate

data class FlightSearch(
    val origin: String,
    val destination: String,
    val departureDate: LocalDate,
    val returnDate: LocalDate,
    val numberOfPassengers: Int,
)
