package parking.domain

import io.micronaut.data.annotation.DateCreated
import io.micronaut.data.annotation.GeneratedValue
import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@MappedEntity("revenue_records")
data class RevenueRecord(
    @field:Id
    @field:GeneratedValue
    val id: Long? = null,

    @field:MappedProperty("parking_session_id")
    val parkingSessionId: Long,

    @field:MappedProperty("sector_code")
    val sectorCode: String,

    @field:MappedProperty("license_plate")
    val licensePlate: String,

    @field:MappedProperty("revenue_date")
    val revenueDate: LocalDate,

    val amount: BigDecimal,

    val currency: String = "BRL",

    @field:DateCreated
    @field:MappedProperty("created_at")
    val createdAt: Instant? = null
)
