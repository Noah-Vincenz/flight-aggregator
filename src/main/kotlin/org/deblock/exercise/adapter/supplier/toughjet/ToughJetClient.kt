package org.deblock.exercise.adapter.supplier.toughjet

import org.deblock.exercise.adapter.supplier.SupplierRestTemplateFactory
import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch
import org.deblock.exercise.domain.port.FlightSupplier
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.getForObject

@Component
class ToughJetClient(
    restTemplateFactory: SupplierRestTemplateFactory,
    @Value("\${suppliers.tough-jet.url}") baseUrl: String,
) : FlightSupplier {

    private val restTemplate = restTemplateFactory.create(baseUrl)

    override val name = NAME

    override fun search(query: FlightSearch): List<Flight> =
        restTemplate.getForObject<Array<ToughJetFlight>>(
            "/flights?from={from}&to={to}&outboundDate={outboundDate}" +
                "&inboundDate={inboundDate}&numberOfAdults={numberOfAdults}",
            mapOf(
                "from" to query.origin,
                "to" to query.destination,
                "outboundDate" to query.departureDate,
                "inboundDate" to query.returnDate,
                "numberOfAdults" to query.numberOfPassengers,
            ),
        ).map { it.toDomain() }

    companion object {
        const val NAME = "ToughJet"
    }
}
