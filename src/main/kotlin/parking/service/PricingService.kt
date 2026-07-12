package parking.service

import jakarta.inject.Singleton
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

@Singleton
class PricingService {

    fun calculateHourlyPrice(
        basePrice: BigDecimal,
        occupiedSpots: Long,
        maxCapacity: Int
    ): BigDecimal {
        require(basePrice >= BigDecimal.ZERO) { "basePrice must not be negative" }
        require(maxCapacity > 0) { "maxCapacity must be positive" }
        require(occupiedSpots >= 0) { "occupiedSpots must not be negative" }
        require(occupiedSpots < maxCapacity) { "Sector is full" }

        val capacity = maxCapacity.toLong()
        val multiplier = when {
            occupiedSpots * 4 < capacity -> DISCOUNTED_MULTIPLIER
            occupiedSpots * 2 <= capacity -> BASE_MULTIPLIER
            occupiedSpots * 4 <= capacity * 3 -> INCREASED_MULTIPLIER
            else -> MAXIMUM_MULTIPLIER
        }

        return basePrice.multiply(multiplier).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
    }

    fun calculateTotal(
        entryTime: Instant,
        exitTime: Instant,
        pricePerHour: BigDecimal
    ): BigDecimal {
        require(!exitTime.isBefore(entryTime)) { "exitTime must not be before entryTime" }
        require(pricePerHour >= BigDecimal.ZERO) { "pricePerHour must not be negative" }

        val duration = Duration.between(entryTime, exitTime)
        if (duration <= FREE_PERIOD) {
            return ZERO_AMOUNT
        }

        val billedHours = BigDecimal.valueOf(duration.toMillis())
            .divide(MILLIS_PER_HOUR, 0, RoundingMode.CEILING)

        return pricePerHour.multiply(billedHours).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
    }

    private companion object {
        const val MONEY_SCALE = 2
        val FREE_PERIOD: Duration = Duration.ofMinutes(30)
        val MILLIS_PER_HOUR: BigDecimal = BigDecimal.valueOf(Duration.ofHours(1).toMillis())
        val ZERO_AMOUNT: BigDecimal = BigDecimal.ZERO.setScale(MONEY_SCALE)
        val DISCOUNTED_MULTIPLIER: BigDecimal = BigDecimal("0.90")
        val BASE_MULTIPLIER: BigDecimal = BigDecimal("1.00")
        val INCREASED_MULTIPLIER: BigDecimal = BigDecimal("1.10")
        val MAXIMUM_MULTIPLIER: BigDecimal = BigDecimal("1.25")
    }
}
