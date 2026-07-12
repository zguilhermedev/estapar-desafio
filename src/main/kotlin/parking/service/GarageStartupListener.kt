package parking.service

import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.StartupEvent
import io.micronaut.runtime.event.annotation.EventListener
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
@Requires(property = "garage.initialization.enabled", value = "true", defaultValue = "true")
class GarageStartupListener(
    private val garageInitializationService: GarageInitializationService
) {

    private val logger = LoggerFactory.getLogger(GarageStartupListener::class.java)

    @EventListener
    fun onStartup(event: StartupEvent) {
        logger.info("Loading garage configuration from simulator")
        garageInitializationService.initialize()
        logger.info("Garage configuration loaded")
    }
}
