package org.deblock.exercise.adapter.supplier.toughjet

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.deblock.exercise.aSearch
import org.deblock.exercise.adapter.supplier.SupplierRestTemplateFactory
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
    components = [ToughJetClient::class, SupplierRestTemplateFactory::class],
    properties = ["suppliers.tough-jet.url=http://tough-jet.test", "suppliers.timeout=1s"],
)
class ToughJetClientTest {

    @Autowired
    private lateinit var client: ToughJetClient

    @Autowired
    private lateinit var server: MockRestServiceServer

    private val searchUrl = "/flights?from=LHR&to=AMS" +
        "&outboundDate=2030-01-10&inboundDate=2030-01-17&numberOfAdults=2"

    @Test
    fun `maps the search to a ToughJet request and its flights to the domain`() {
        respondWith(basePrice = "100.00", tax = "20.00", discount = "10")

        val flight = client.search(aSearch).single()

        assertThat(flight.airline).isEqualTo("easyJet")
        assertThat(flight.supplier).isEqualTo("ToughJet")
        assertThat(flight.departureAirportCode).isEqualTo("LHR")
        assertThat(flight.destinationAirportCode).isEqualTo("AMS")
        assertThat(flight.departureDate).isEqualTo(LocalDateTime.of(2030, 1, 10, 8, 0))
        assertThat(flight.arrivalDate).isEqualTo(LocalDateTime.of(2030, 1, 10, 10, 30))
        server.verify()
    }

    @Test
    fun `applies the discount to the base price and adds tax on top`() {
        respondWith(basePrice = "100.00", tax = "20.00", discount = "10")

        assertThat(client.search(aSearch).single().fare).isEqualByComparingTo(BigDecimal("110.00"))
    }

    @Test
    fun `keeps full precision on fares for the caller to round`() {
        respondWith(basePrice = "129.99", tax = "15.50", discount = "15")

        assertThat(client.search(aSearch).single().fare).isEqualByComparingTo(BigDecimal("125.9915"))
    }

    @Test
    fun `propagates supplier errors`() {
        server.expect(requestTo(searchUrl)).andRespond(withServerError())

        assertThatThrownBy { client.search(aSearch) }.isInstanceOf(HttpServerErrorException::class.java)
    }

    private fun respondWith(basePrice: String, tax: String, discount: String) {
        server.expect(requestTo(searchUrl))
            .andExpect(method(HttpMethod.GET))
            .andRespond(
                withSuccess(
                    """
                    [{
                      "carrier": "easyJet",
                      "basePrice": $basePrice,
                      "tax": $tax,
                      "discount": $discount,
                      "departureAirportName": "LHR",
                      "arrivalAirportName": "AMS",
                      "outboundDateTime": "2030-01-10T08:00:00Z",
                      "inboundDateTime": "2030-01-10T10:30:00Z"
                    }]
                    """,
                    MediaType.APPLICATION_JSON,
                ),
            )
    }
}
