package org.deblock.exercise

import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

val aSearch = FlightSearch(
    origin = "LHR",
    destination = "AMS",
    departureDate = LocalDate.of(2030, 1, 10),
    returnDate = LocalDate.of(2030, 1, 17),
    numberOfPassengers = 2,
)

fun aFlight(fare: String, supplier: String = "CrazyAir") = Flight(
    airline = "Deblock Air",
    supplier = supplier,
    fare = BigDecimal(fare),
    departureAirportCode = "LHR",
    destinationAirportCode = "AMS",
    departureDate = LocalDateTime.of(2030, 1, 10, 8, 0),
    arrivalDate = LocalDateTime.of(2030, 1, 10, 10, 30),
)
