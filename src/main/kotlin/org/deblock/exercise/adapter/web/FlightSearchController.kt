package org.deblock.exercise.adapter.web

import jakarta.validation.Valid
import org.deblock.exercise.application.FlightSearchService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/flights")
class FlightSearchController(private val flightSearchService: FlightSearchService) {

    @GetMapping
    fun search(@Valid request: FlightSearchRequest): List<FlightResponse> =
        flightSearchService.search(request.toDomain()).map(FlightResponse::from)
}
