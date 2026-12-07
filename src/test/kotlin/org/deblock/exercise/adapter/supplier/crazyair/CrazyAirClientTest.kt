package org.deblock.exercise.adapter.supplier.crazyair

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.deblock.exercise.aSearch
import org.deblock.exercise.adapter.supplier.SupplierRestTemplateFactory
import org.deblock.exercise.domain.Flight
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.HttpServerErrorException
import java.math.BigDecimal
import java.time.LocalDateTime

@RestClientTest(
    components = [CrazyAirClient::class, SupplierRestTemplateFactory::class],
    properties = ["suppliers.crazy-air.url=http://crazy-air.test", "suppliers.timeout=1s"],
)
class CrazyAirClientTest {

    @Autowired
    private lateinit var client: CrazyAirClient

    @Autowired
    private lateinit var server: MockRestServiceServer

    private val searchUrl = "/flights?origin=LHR&destination=AMS" +
        "&departureDate=2030-01-10&returnDate=2030-01-17&passengerCount=2"

    @Test
    fun `maps the search to a CrazyAir request and its flights to the domain`() {
        server.expect(requestTo(searchUrl))
            .andExpect(method(HttpMethod.GET))
            .andRespond(
                withSuccess(
                    """
                    [{
                      "airline": "British Airways",
                      "price": 249.999,
                      "cabinclass": "E",
                      "departureAirportCode": "LHR",
                      "destinationAirportCode": "AMS",
                      "departureDate": "2030-01-10T08:00:00",
                      "arrivalDate": "2030-01-10T10:30:00"
                    }]
                    """,
                    MediaType.APPLICATION_JSON,
                ),
            )

        val flights = client.search(aSearch)

        assertThat(flights).containsExactly(
            Flight(
                airline = "British Airways",
                supplier = "CrazyAir",
                fare = BigDecimal("249.999"),
                departureAirportCode = "LHR",
                destinationAirportCode = "AMS",
                departureDate = LocalDateTime.of(2030, 1, 10, 8, 0),
                arrivalDate = LocalDateTime.of(2030, 1, 10, 10, 30),
            ),
        )
        server.verify()
    }

    @Test
    fun `propagates supplier errors`() {
        server.expect(requestTo(searchUrl)).andRespond(withServerError())

        assertThatThrownBy { client.search(aSearch) }.isInstanceOf(HttpServerErrorException::class.java)
    }
}
