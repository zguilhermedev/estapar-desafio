package parking.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class PricingServiceTest {

    private val pricingService = PricingService()

    @Test
    fun `calculates dynamic price at occupancy boundaries`() {
        val cases = listOf(
            PriceCase(24, "9.00"),
            PriceCase(25, "10.00"),
            PriceCase(50, "10.00"),
            PriceCase(51, "11.00"),
            PriceCase(75, "11.00"),
            PriceCase(76, "12.50"),
            PriceCase(99, "12.50")
        )

        cases.forEach { case ->
            assertEquals(
                BigDecimal(case.expectedPrice),
                pricingService.calculateHourlyPrice(
                    basePrice = BigDecimal("10.00"),
                    occupiedSpots = case.occupiedSpots,
                    maxCapacity = 100
                ),
                "Unexpected price for ${case.occupiedSpots}% occupancy"
            )
        }
    }

    @Test
    fun `rejects dynamic price when sector is full`() {
        assertThrows(IllegalArgumentException::class.java) {
            pricingService.calculateHourlyPrice(
                basePrice = BigDecimal("10.00"),
                occupiedSpots = 100,
                maxCapacity = 100
            )
        }
    }

    @Test
    fun `calculates free period and rounds billed hours up`() {
        val entryTime = Instant.parse("2025-01-01T12:00:00Z")
        val cases = listOf(
            DurationCase("2025-01-01T12:30:00Z", "0.00"),
            DurationCase("2025-01-01T12:31:00Z", "10.00"),
            DurationCase("2025-01-01T13:00:00Z", "10.00"),
            DurationCase("2025-01-01T13:01:00Z", "20.00")
        )

        cases.forEach { case ->
            assertEquals(
                BigDecimal(case.expectedAmount),
                pricingService.calculateTotal(
                    entryTime = entryTime,
                    exitTime = Instant.parse(case.exitTime),
                    pricePerHour = BigDecimal("10.00")
                ),
                "Unexpected amount for exit at ${case.exitTime}"
            )
        }
    }

    @Test
    fun `rounds monetary values to two decimal places`() {
        assertEquals(
            BigDecimal("11.01"),
            pricingService.calculateHourlyPrice(
                basePrice = BigDecimal("10.01"),
                occupiedSpots = 51,
                maxCapacity = 100
            )
        )
    }

    @Test
    fun `rejects exit before entry`() {
        assertThrows(IllegalArgumentException::class.java) {
            pricingService.calculateTotal(
                entryTime = Instant.parse("2025-01-01T12:00:00Z"),
                exitTime = Instant.parse("2025-01-01T11:59:59Z"),
                pricePerHour = BigDecimal("10.00")
            )
        }
    }

    private data class PriceCase(
        val occupiedSpots: Long,
        val expectedPrice: String
    )

    private data class DurationCase(
        val exitTime: String,
        val expectedAmount: String
    )
}
