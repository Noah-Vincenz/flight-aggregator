package org.deblock.exercise.adapter.web

import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import org.deblock.exercise.domain.FlightSearch
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.format.annotation.DateTimeFormat.ISO
import java.time.LocalDate

private const val IATA_CODE = "^[A-Z]{3}$"
private const val IATA_CODE_MESSAGE = "must be a 3 letter IATA code"

// nullable so a missing parameter becomes a validation error instead of a binding crash
data class FlightSearchRequest(
    @field:NotNull @field:Pattern(regexp = IATA_CODE, message = IATA_CODE_MESSAGE)
    val origin: String?,

    @field:NotNull @field:Pattern(regexp = IATA_CODE, message = IATA_CODE_MESSAGE)
    val destination: String?,

    @field:NotNull @DateTimeFormat(iso = ISO.DATE)
    val departureDate: LocalDate?,

    @field:NotNull @DateTimeFormat(iso = ISO.DATE)
    val returnDate: LocalDate?,

    @field:NotNull @field:Min(1) @field:Max(4)
    val numberOfPassengers: Int?,
) {
    @get:AssertTrue(message = "returnDate must not be before departureDate")
    val isReturnOnOrAfterDeparture: Boolean
        get() = departureDate == null || returnDate == null || !returnDate.isBefore(departureDate)

    fun toDomain() = FlightSearch(
        origin = origin!!,
        destination = destination!!,
        departureDate = departureDate!!,
        returnDate = returnDate!!,
        numberOfPassengers = numberOfPassengers!!,
    )
}
