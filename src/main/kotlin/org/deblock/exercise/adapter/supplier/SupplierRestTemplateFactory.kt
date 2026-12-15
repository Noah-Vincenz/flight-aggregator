package org.deblock.exercise.adapter.supplier

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.web.client.RestTemplateBuilder
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.time.Duration

@Component
class SupplierRestTemplateFactory(
    private val restTemplateBuilder: RestTemplateBuilder,
    @Value("\${suppliers.timeout}") private val timeout: Duration,
) {
    fun create(baseUrl: String): RestTemplate =
        restTemplateBuilder
            .rootUri(baseUrl)
            .setConnectTimeout(timeout)
            .setReadTimeout(timeout)
            .build()
}
