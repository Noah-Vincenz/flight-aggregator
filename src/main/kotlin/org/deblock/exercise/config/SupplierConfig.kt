package org.deblock.exercise.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Configuration
class SupplierConfig {

    // supplier calls are blocking I/O, so a virtual thread each is cheap
    @Bean(destroyMethod = "close")
    fun supplierExecutor(): ExecutorService =
        Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("supplier-", 0).factory())
}
