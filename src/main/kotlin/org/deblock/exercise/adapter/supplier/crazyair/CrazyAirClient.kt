package org.deblock.exercise.adapter.supplier.crazyair

import org.deblock.exercise.adapter.supplier.SupplierRestTemplateFactory
import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch
import org.deblock.exercise.domain.port.FlightSupplier
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.getForObject

@Component
class CrazyAirClient(
    restTemplateFactory: SupplierRestTemplateFactory,
    @Value("\${suppliers.crazy-air.url}") baseUrl: String,
) : FlightSupplier {

    private val restTemplate = restTemplateFactory.create(baseUrl)

    override val name = NAME

    override fun search(query: FlightSearch): List<Flight> =
        restTemplate.getForObject<Array<CrazyAirFlight>>(
            "/flights?origin={origin}&destination={destination}&departureDate={departureDate}" +
                "&returnDate={returnDate}&passengerCount={passengerCount}",
            mapOf(
                "origin" to query.origin,
                "destination" to query.destination,
                "departureDate" to query.departureDate,
                "returnDate" to query.returnDate,
                "passengerCount" to query.numberOfPassengers,
            ),
        ).map { it.toDomain() }

    companion object {
        const val NAME = "CrazyAir"
    }
}
