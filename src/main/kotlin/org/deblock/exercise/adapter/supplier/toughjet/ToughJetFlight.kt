package org.deblock.exercise.adapter.supplier.toughjet

import org.deblock.exercise.domain.Flight
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

data class ToughJetFlight(
    val carrier: String,
    val basePrice: BigDecimal,
    val tax: BigDecimal,
    val discount: BigDecimal,
    val departureAirportName: String,
    val arrivalAirportName: String,
    val outboundDateTime: Instant,
    val inboundDateTime: Instant,
) {
    fun toDomain() = Flight(
        airline = carrier,
        supplier = ToughJetClient.NAME,
        fare = fare(),
        departureAirportCode = departureAirportName,
        destinationAirportCode = arrivalAirportName,
        departureDate = LocalDateTime.ofInstant(outboundDateTime, ZoneOffset.UTC),
        arrivalDate = LocalDateTime.ofInstant(inboundDateTime, ZoneOffset.UTC),
    )

    // the discount is a percentage off the base price; tax is charged on top, undiscounted
    private fun fare(): BigDecimal {
        val discountFactor = BigDecimal.ONE - discount.movePointLeft(2)
        return basePrice * discountFactor + tax
    }
}
