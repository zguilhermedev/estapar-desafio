package parking.service

import jakarta.inject.Singleton
import parking.api.dto.RevenueResponse
import parking.domain.exception.InvalidRequestException
import parking.domain.exception.ParkingErrorCode
import parking.domain.exception.ResourceNotFoundException
import parking.repository.RevenueRecordRepository
import parking.repository.SectorRepository
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

@Singleton
class RevenueService(
    private val revenueRecordRepository: RevenueRecordRepository,
    private val sectorRepository: SectorRepository
) {

    fun getRevenue(date: LocalDate, sector: String): RevenueResponse {
        val sectorCode = sector.trim()
        if (sectorCode.isBlank()) {
            throw InvalidRequestException(message = "sector is required")
        }
        if (!sectorRepository.existsById(sectorCode)) {
            throw ResourceNotFoundException(
                ParkingErrorCode.SECTOR_NOT_FOUND,
                "Sector not found"
            )
        }

        val amount = revenueRecordRepository
            .sumAmountBySectorAndDate(sectorCode, date)
            .setScale(MONEY_SCALE, RoundingMode.HALF_UP)

        return RevenueResponse(
            amount = amount,
            currency = CURRENCY,
            timestamp = Instant.now()
        )
    }

    private companion object {
        const val MONEY_SCALE = 2
        const val CURRENCY = "BRL"
    }
}
