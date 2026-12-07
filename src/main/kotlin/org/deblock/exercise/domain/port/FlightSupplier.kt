package org.deblock.exercise.domain.port

import org.deblock.exercise.domain.Flight
import org.deblock.exercise.domain.FlightSearch

interface FlightSupplier {
    val name: String

    fun search(query: FlightSearch): List<Flight>
}
