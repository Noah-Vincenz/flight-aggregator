package org.deblock.exercise.application

import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch
import org.deblock.exercise.domain.SuppliersUnavailableException
import org.deblock.exercise.domain.port.FlightSupplier
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

@Service
class FlightSearchService(
    private val suppliers: List<FlightSupplier>,
    private val supplierExecutor: Executor,
) {
    fun search(query: FlightSearch): List<Flight> {
        val results = suppliers
            .map { supplier -> CompletableFuture.supplyAsync({ searchSafely(supplier, query) }, supplierExecutor) }
            .map { it.join() }

        if (results.all { it.isFailure }) throw SuppliersUnavailableException()

        return results
            .flatMap { it.getOrDefault(emptyList()) }
            .sortedBy { it.fare }
    }

    // one supplier being down should not hide the flights the others found
    private fun searchSafely(supplier: FlightSupplier, query: FlightSearch): Result<List<Flight>> =
        try {
            Result.success(supplier.search(query))
        } catch (e: Exception) {
            log.warn("Flight supplier {} failed for {}", supplier.name, query, e)
            Result.failure(e)
        }

    private companion object {
        val log = LoggerFactory.getLogger(FlightSearchService::class.java)
    }
}
