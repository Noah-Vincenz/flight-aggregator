package org.deblock.exercise

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.skyscreamer.jsonassert.JSONAssert
import org.skyscreamer.jsonassert.JSONCompareMode
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.client.getForEntity
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = ["suppliers.timeout=1s"])
class FlightSearchIntegrationTest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @AfterEach
    fun resetStubs() = wireMock.resetAll()

    @Test
    fun `aggregates flights from all suppliers ordered by fare`() {
        wireMock.stubFor(
            get(urlPathEqualTo("/crazy-air/flights"))
                .withQueryParam("origin", equalTo("LHR"))
                .withQueryParam("destination", equalTo("AMS"))
                .withQueryParam("departureDate", equalTo("2030-01-10"))
                .withQueryParam("returnDate", equalTo("2030-01-17"))
                .withQueryParam("passengerCount", equalTo("2"))
                .willReturn(
                    okJson(
                        """
                        [{
                          "airline": "British Airways", "price": 210.5, "cabinclass": "E",
                          "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
                          "departureDate": "2030-01-10T09:00:00", "arrivalDate": "2030-01-10T11:15:00"
                        }, {
                          "airline": "KLM", "price": 99.999, "cabinclass": "B",
                          "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
                          "departureDate": "2030-01-10T06:00:00", "arrivalDate": "2030-01-10T08:20:00"
                        }]
                        """,
                    ),
                ),
        )
        wireMock.stubFor(
            get(urlPathEqualTo("/tough-jet/flights"))
                .withQueryParam("from", equalTo("LHR"))
                .withQueryParam("to", equalTo("AMS"))
                .withQueryParam("outboundDate", equalTo("2030-01-10"))
                .withQueryParam("inboundDate", equalTo("2030-01-17"))
                .withQueryParam("numberOfAdults", equalTo("2"))
                .willReturn(
                    okJson(
                        """
                        [{
                          "carrier": "easyJet", "basePrice": 150, "tax": 25.5, "discount": 20,
                          "departureAirportName": "LHR", "arrivalAirportName": "AMS",
                          "outboundDateTime": "2030-01-10T12:00:00Z", "inboundDateTime": "2030-01-10T14:10:00Z"
                        }]
                        """,
                    ),
                ),
        )

        val response = restTemplate.getForEntity<String>(SEARCH_URL)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        JSONAssert.assertEquals(
            """
            [{
              "airline": "KLM", "supplier": "CrazyAir", "fare": 100.00,
              "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
              "departureDate": "2030-01-10T06:00:00", "arrivalDate": "2030-01-10T08:20:00"
            }, {
              "airline": "easyJet", "supplier": "ToughJet", "fare": 145.50,
              "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
              "departureDate": "2030-01-10T12:00:00", "arrivalDate": "2030-01-10T14:10:00"
            }, {
              "airline": "British Airways", "supplier": "CrazyAir", "fare": 210.50,
              "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
              "departureDate": "2030-01-10T09:00:00", "arrivalDate": "2030-01-10T11:15:00"
            }]
            """,
            response.body,
            JSONCompareMode.STRICT,
        )
    }

    @Test
    fun `returns the remaining flights when a supplier is too slow to answer`() {
        wireMock.stubFor(
            get(urlPathEqualTo("/crazy-air/flights")).willReturn(
                okJson(
                    """
                    [{
                      "airline": "KLM", "price": 99.99, "cabinclass": "E",
                      "departureAirportCode": "LHR", "destinationAirportCode": "AMS",
                      "departureDate": "2030-01-10T06:00:00", "arrivalDate": "2030-01-10T08:20:00"
                    }]
                    """,
                ),
            ),
        )
        wireMock.stubFor(
            get(urlPathEqualTo("/tough-jet/flights")).willReturn(
                okJson(
                    """
                    [{
                      "carrier": "easyJet", "basePrice": 50, "tax": 5, "discount": 0,
                      "departureAirportName": "LHR", "arrivalAirportName": "AMS",
                      "outboundDateTime": "2030-01-10T12:00:00Z", "inboundDateTime": "2030-01-10T14:10:00Z"
                    }]
                    """,
                ).withFixedDelay(5_000),
            ),
        )

        val response = restTemplate.getForEntity<String>(SEARCH_URL)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        JSONAssert.assertEquals("""[{"airline": "KLM", "supplier": "CrazyAir"}]""", response.body, JSONCompareMode.STRICT_ORDER)
    }

    companion object {
        private const val SEARCH_URL =
            "/flights?origin=LHR&destination=AMS&departureDate=2030-01-10&returnDate=2030-01-17&numberOfPassengers=2"

        private val wireMock = WireMockServer(wireMockConfig().dynamicPort()).apply { start() }

        @JvmStatic
        @AfterAll
        fun stopWireMock() = wireMock.stop()

        @JvmStatic
        @DynamicPropertySource
        fun supplierUrls(registry: DynamicPropertyRegistry) {
            registry.add("suppliers.crazy-air.url") { "${wireMock.baseUrl()}/crazy-air" }
            registry.add("suppliers.tough-jet.url") { "${wireMock.baseUrl()}/tough-jet" }
        }
    }
}
