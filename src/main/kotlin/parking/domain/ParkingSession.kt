package parking.domain

import io.micronaut.data.annotation.DateCreated
import io.micronaut.data.annotation.DateUpdated
import io.micronaut.data.annotation.GeneratedValue
import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import io.micronaut.data.annotation.TypeDef
import io.micronaut.data.model.DataType
import parking.domain.enums.SessionStatus
import java.math.BigDecimal
import java.time.Instant

@MappedEntity("parking_sessions")
data class ParkingSession(
    @field:Id
    @field:GeneratedValue
    val id: Long? = null,

    @field:MappedProperty("license_plate")
    val licensePlate: String,

    @field:MappedProperty("sector_code")
    val sectorCode: String? = null,

    @field:MappedProperty("spot_id")
    val spotId: Long? = null,

    @field:MappedProperty("entry_time")
    val entryTime: Instant,

    @field:MappedProperty("parked_time")
    val parkedTime: Instant? = null,

    @field:MappedProperty("exit_time")
    val exitTime: Instant? = null,

    @field:MappedProperty("price_per_hour")
    val pricePerHour: BigDecimal? = null,

    @field:TypeDef(type = DataType.STRING)
    val status: SessionStatus = SessionStatus.OPEN,

    @field:DateCreated
    @field:MappedProperty("created_at")
    val createdAt: Instant? = null,

    @field:DateUpdated
    @field:MappedProperty("updated_at")
    val updatedAt: Instant? = null
)
