package parking.service

import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import parking.domain.ParkingSpot
import parking.domain.Sector
import parking.repository.ParkingSpotRepository
import parking.repository.SectorRepository
import parking.simulator.GarageConfigurationResponse
import parking.simulator.GarageSimulatorClient

@Singleton
open class GarageInitializationService(
    private val garageSimulatorClient: GarageSimulatorClient,
    private val sectorRepository: SectorRepository,
    private val parkingSpotRepository: ParkingSpotRepository
) {

    @Transactional
    open fun initialize() {
        val configuration = garageSimulatorClient.getGarage()
        validate(configuration)

        configuration.garage.forEach { sectorResponse ->
            val existingSector = sectorRepository.findById(sectorResponse.sector)
            val sector = existingSector
                .map {
                    it.copy(
                        basePrice = sectorResponse.basePrice,
                        maxCapacity = sectorResponse.maxCapacity
                    )
                }
                .orElse(
                    Sector(
                        code = sectorResponse.sector,
                        basePrice = sectorResponse.basePrice,
                        maxCapacity = sectorResponse.maxCapacity
                    )
                )

            if (existingSector.isPresent) {
                sectorRepository.update(sector)
            } else {
                sectorRepository.save(sector)
            }
        }

        configuration.spots.forEach { spotResponse ->
            val existingSpot = parkingSpotRepository.findById(spotResponse.id)
            val spot = existingSpot
                .map {
                    it.copy(
                        sectorCode = spotResponse.sector,
                        lat = spotResponse.lat,
                        lng = spotResponse.lng
                    )
                }
                .orElse(
                    ParkingSpot(
                        id = spotResponse.id,
                        sectorCode = spotResponse.sector,
                        lat = spotResponse.lat,
                        lng = spotResponse.lng
                    )
                )

            if (existingSpot.isPresent) {
                parkingSpotRepository.update(spot)
            } else {
                parkingSpotRepository.save(spot)
            }
        }
    }

    private fun validate(configuration: GarageConfigurationResponse) {
        val sectorCodes = configuration.garage.map { it.sector }.toSet()
        val unknownSpotSectors = configuration.spots
            .map { it.sector }
            .filterNot { it in sectorCodes }
            .distinct()

        require(unknownSpotSectors.isEmpty()) {
            "Simulator returned spots for unknown sectors: ${unknownSpotSectors.joinToString()}"
        }
    }
}
