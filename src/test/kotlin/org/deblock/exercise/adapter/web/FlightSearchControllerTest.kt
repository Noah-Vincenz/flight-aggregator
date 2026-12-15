package org.deblock.exercise.adapter.web

import org.deblock.exercise.aFlight
import org.deblock.exercise.aSearch
import org.deblock.exercise.application.FlightSearchService
import org.deblock.exercise.domain.SuppliersUnavailableException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@WebMvcTest(FlightSearchController::class)
class FlightSearchControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockBean
    private lateinit var flightSearchService: FlightSearchService

    private val validParams = mapOf(
        "origin" to "LHR",
        "destination" to "AMS",
        "departureDate" to "2030-01-10",
        "returnDate" to "2030-01-17",
        "numberOfPassengers" to "2",
    )

    @Test
    fun `returns the flights found for the search with fares rounded to 2 decimals`() {
        given(flightSearchService.search(aSearch)).willReturn(listOf(aFlight("123.455", "ToughJet")))

        searchFlights(validParams)
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        [{
                          "airline": "Deblock Air",
                          "supplier": "ToughJet",
                          "fare": 123.46,
                          "departureAirportCode": "LHR",
                          "destinationAirportCode": "AMS",
                          "departureDate": "2030-01-10T08:00:00",
                          "arrivalDate": "2030-01-10T10:30:00"
                        }]
                        """,
                        strict = true,
                    )
                }
            }
    }

    @ParameterizedTest(name = "{0}={1}")
    @CsvSource(
        "origin, LH, must be a 3 letter IATA code",
        "origin, lhr, must be a 3 letter IATA code",
        "destination, AMST, must be a 3 letter IATA code",
        "departureDate, 10/01/2030, invalid value '10/01/2030'",
        "numberOfPassengers, 0, must be greater than or equal to 1",
        "numberOfPassengers, 5, must be less than or equal to 4",
        "numberOfPassengers, two, invalid value 'two'",
    )
    fun `rejects an invalid search`(name: String, value: String, message: String) {
        searchFlights(validParams + (name to value))
            .andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.$name") { value(message) }
            }
        verifyNoInteractions(flightSearchService)
    }

    @Test
    fun `rejects a return date before the departure date`() {
        searchFlights(validParams + ("returnDate" to "2030-01-09"))
            .andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.returnOnOrAfterDeparture") { value("returnDate must not be before departureDate") }
            }
    }

    @Test
    fun `rejects a search with a missing parameter`() {
        searchFlights(validParams - "departureDate")
            .andExpect {
                status { isBadRequest() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
                jsonPath("$.errors.departureDate") { value("must not be null") }
            }
    }

    @Test
    fun `returns service unavailable when no supplier can be reached`() {
        given(flightSearchService.search(aSearch)).willThrow(SuppliersUnavailableException())

        searchFlights(validParams)
            .andExpect {
                status { isServiceUnavailable() }
                jsonPath("$.detail") { value("No flight supplier could be reached") }
            }
    }

    private fun searchFlights(params: Map<String, String>) =
        mockMvc.get("/flights") { params.forEach { (name, value) -> param(name, value) } }
}
