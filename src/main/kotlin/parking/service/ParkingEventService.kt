package parking.service

import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import parking.api.dto.WebhookEventRequest
import parking.domain.ParkingSession
import parking.domain.RevenueRecord
import parking.domain.enums.EventType
import parking.domain.enums.SessionStatus
import parking.domain.enums.SpotStatus
import parking.domain.exception.BusinessConflictException
import parking.domain.exception.InvalidRequestException
import parking.domain.exception.ParkingErrorCode
import parking.domain.exception.ResourceNotFoundException
import parking.repository.ParkingSessionRepository
import parking.repository.ParkingSpotRepository
import parking.repository.RevenueRecordRepository
import parking.repository.SectorRepository
import java.time.Instant
import java.time.ZoneOffset

@Singleton
open class ParkingEventService(
    private val parkingSessionRepository: ParkingSessionRepository,
    private val parkingSpotRepository: ParkingSpotRepository,
    private val sectorRepository: SectorRepository,
    private val revenueRecordRepository: RevenueRecordRepository,
    private val pricingService: PricingService
) {

    @Transactional
    open fun process(request: WebhookEventRequest) {
        val licensePlate = request.licensePlate.trim()
        if (licensePlate.isBlank()) {
            throw InvalidRequestException(message = "licensePlate is required")
        }

        when (request.eventType) {
            EventType.ENTRY -> handleEntry(licensePlate, request.requiredEntryTime())
            EventType.PARKED -> handleParked(licensePlate, request)
            EventType.EXIT -> handleExit(licensePlate, request.requiredExitTime())
        }
    }

    private fun handleEntry(licensePlate: String, entryTime: Instant) {
        if (findActiveSession(licensePlate) != null) {
            return
        }

        parkingSessionRepository.save(
            ParkingSession(
                licensePlate = licensePlate,
                entryTime = entryTime,
                status = SessionStatus.OPEN
            )
        )
    }

    private fun handleParked(licensePlate: String, request: WebhookEventRequest) {
        val spot = parkingSpotRepository.findByLatAndLng(
            request.requiredLat(),
            request.requiredLng()
        ).orElseThrow {
            ResourceNotFoundException(
                ParkingErrorCode.PARKING_SPOT_NOT_FOUND,
                "Parking spot not found"
            )
        }

        if (spot.status != SpotStatus.AVAILABLE) {
            throw BusinessConflictException(
                ParkingErrorCode.PARKING_SPOT_OCCUPIED,
                "Parking spot is already occupied"
            )
        }

        val sector = sectorRepository.findById(spot.sectorCode)
            .orElseThrow {
                ResourceNotFoundException(
                    ParkingErrorCode.SECTOR_NOT_FOUND,
                    "Sector not found"
                )
            }
        val occupiedSpots = parkingSpotRepository.countBySectorCodeAndStatus(
            spot.sectorCode,
            SpotStatus.OCCUPIED
        )
        if (occupiedSpots >= sector.maxCapacity) {
            throw BusinessConflictException(
                ParkingErrorCode.SECTOR_FULL,
                "Sector is full"
            )
        }

        val session = parkingSessionRepository
            .findByLicensePlateAndStatus(licensePlate, SessionStatus.OPEN)
            .orElseGet {
                if (parkingSessionRepository
                        .findByLicensePlateAndStatus(licensePlate, SessionStatus.PARKED)
                        .isPresent
                ) {
                    throw BusinessConflictException(
                        ParkingErrorCode.INVALID_EVENT_STATE,
                        "Vehicle is already parked"
                    )
                }

                throw ResourceNotFoundException(
                    ParkingErrorCode.PARKING_SESSION_NOT_FOUND,
                    "Open parking session not found"
                )
            }
        val pricePerHour = pricingService.calculateHourlyPrice(
            sector.basePrice,
            occupiedSpots,
            sector.maxCapacity
        )

        parkingSpotRepository.update(
            spot.copy(
                status = SpotStatus.OCCUPIED,
                occupiedLicensePlate = licensePlate
            )
        )

        parkingSessionRepository.update(
            session.copy(
                sectorCode = spot.sectorCode,
                spotId = spot.id,
                parkedTime = Instant.now(),
                pricePerHour = pricePerHour,
                status = SessionStatus.PARKED
            )
        )
    }

    private fun handleExit(licensePlate: String, exitTime: Instant) {
        val parkedSession = parkingSessionRepository
            .findByLicensePlateAndStatus(licensePlate, SessionStatus.PARKED)
        if (parkedSession.isEmpty) {
            if (parkingSessionRepository
                    .findByLicensePlateAndStatus(licensePlate, SessionStatus.OPEN)
                    .isPresent
            ) {
                throw BusinessConflictException(
                    ParkingErrorCode.INVALID_EVENT_STATE,
                    "Vehicle has not been parked yet"
                )
            }

            throw ResourceNotFoundException(
                ParkingErrorCode.PARKING_SESSION_NOT_FOUND,
                "Parked parking session not found"
            )
        }
        val session = parkedSession.get()
        if (exitTime.isBefore(session.entryTime)) {
            throw InvalidRequestException(
                ParkingErrorCode.INVALID_EXIT_TIME,
                "exitTime must not be before entryTime"
            )
        }

        val sessionId = checkNotNull(session.id) { "Parking session id is required" }
        val sectorCode = checkNotNull(session.sectorCode) { "Parking session sector is required" }
        val pricePerHour = checkNotNull(session.pricePerHour) { "Parking session price is required" }
        val amount = pricingService.calculateTotal(session.entryTime, exitTime, pricePerHour)

        val spotId = checkNotNull(session.spotId) { "Parking session spot is required" }
        val spot = parkingSpotRepository.findById(spotId)
            .orElseThrow { IllegalStateException("Parking session spot does not exist") }
        parkingSpotRepository.update(
            spot.copy(
                status = SpotStatus.AVAILABLE,
                occupiedLicensePlate = null
            )
        )

        parkingSessionRepository.update(
            session.copy(
                exitTime = exitTime,
                status = SessionStatus.CLOSED
            )
        )

        revenueRecordRepository.save(
            RevenueRecord(
                parkingSessionId = sessionId,
                sectorCode = sectorCode,
                licensePlate = licensePlate,
                revenueDate = exitTime.atZone(ZoneOffset.UTC).toLocalDate(),
                amount = amount
            )
        )
    }

    private fun findActiveSession(licensePlate: String): ParkingSession? =
        parkingSessionRepository
            .findByLicensePlateAndStatus(licensePlate, SessionStatus.PARKED)
            .orElseGet {
                parkingSessionRepository
                    .findByLicensePlateAndStatus(licensePlate, SessionStatus.OPEN)
                    .orElse(null)
            }

    private fun WebhookEventRequest.requiredEntryTime(): Instant =
        entryTime ?: throw InvalidRequestException(message = "entryTime is required for ENTRY event")

    private fun WebhookEventRequest.requiredExitTime(): Instant =
        exitTime ?: throw InvalidRequestException(message = "exitTime is required for EXIT event")

    private fun WebhookEventRequest.requiredLat() =
        lat ?: throw InvalidRequestException(message = "lat is required for PARKED event")

    private fun WebhookEventRequest.requiredLng() =
        lng ?: throw InvalidRequestException(message = "lng is required for PARKED event")
}
