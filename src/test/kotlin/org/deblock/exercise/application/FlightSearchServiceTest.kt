package org.deblock.exercise.application

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.deblock.exercise.aFlight
import org.deblock.exercise.aSearch
import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch
import org.deblock.exercise.domain.SuppliersUnavailableException
import org.deblock.exercise.domain.port.FlightSupplier
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class FlightSearchServiceTest {

    private val executor = Executors.newVirtualThreadPerTaskExecutor()

    @AfterEach
    fun tearDown() = executor.close()

    @Test
    fun `merges flights from all suppliers ordered by fare`() {
        val service = FlightSearchService(
            listOf(
                StubSupplier("CrazyAir") { listOf(aFlight("300.00", "CrazyAir"), aFlight("100.00", "CrazyAir")) },
                StubSupplier("ToughJet") { listOf(aFlight("200.00", "ToughJet")) },
            ),
            executor,
        )

        val flights = service.search(aSearch)

        assertThat(flights.map { it.supplier to it.fare.toPlainString() }).containsExactly(
            "CrazyAir" to "100.00",
            "ToughJet" to "200.00",
            "CrazyAir" to "300.00",
        )
    }

    @Test
    fun `passes the search to every supplier`() {
        val received = mutableListOf<FlightSearch>()
        val service = FlightSearchService(
            listOf("CrazyAir", "ToughJet").map { name ->
                StubSupplier(name) { synchronized(received) { received += it }; emptyList() }
            },
            executor,
        )

        service.search(aSearch)

        assertThat(received).containsExactly(aSearch, aSearch)
    }

    @Test
    fun `returns the other suppliers' flights when one supplier fails`() {
        val service = FlightSearchService(
            listOf(
                StubSupplier("CrazyAir") { throw IllegalStateException("boom") },
                StubSupplier("ToughJet") { listOf(aFlight("200.00", "ToughJet")) },
            ),
            executor,
        )

        assertThat(service.search(aSearch).map { it.supplier }).containsExactly("ToughJet")
    }

    @Test
    fun `returns an empty list when suppliers respond without flights`() {
        val service = FlightSearchService(listOf(StubSupplier("CrazyAir") { emptyList() }), executor)

        assertThat(service.search(aSearch)).isEmpty()
    }

    @Test
    fun `fails when every supplier fails`() {
        val service = FlightSearchService(
            listOf(
                StubSupplier("CrazyAir") { throw IllegalStateException("boom") },
                StubSupplier("ToughJet") { throw IllegalStateException("boom") },
            ),
            executor,
        )

        assertThatThrownBy { service.search(aSearch) }.isInstanceOf(SuppliersUnavailableException::class.java)
    }

    @Test
    fun `queries suppliers in parallel`() {
        // each supplier waits for the other, so a sequential fan-out times out and finds no flights
        val bothCalled = CyclicBarrier(2)
        val awaitOther: (FlightSearch) -> List<Flight> = {
            bothCalled.await(5, TimeUnit.SECONDS)
            listOf(aFlight("100.00"))
        }
        val service = FlightSearchService(listOf(StubSupplier("A", awaitOther), StubSupplier("B", awaitOther)), executor)

        assertThat(service.search(aSearch)).hasSize(2)
    }

    private class StubSupplier(
        override val name: String,
        private val respond: (FlightSearch) -> List<Flight>,
    ) : FlightSupplier {
        override fun search(query: FlightSearch) = respond(query)
    }
}
