package parking.simulator

import io.micronaut.http.annotation.Get
import io.micronaut.http.client.annotation.Client

@Client("\${garage.simulator.url}")
interface GarageSimulatorClient {

    @Get("/garage")
    fun getGarage(): GarageConfigurationResponse
}
