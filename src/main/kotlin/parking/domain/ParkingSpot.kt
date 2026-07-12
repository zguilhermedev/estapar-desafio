package parking.domain

import io.micronaut.data.annotation.DateCreated
import io.micronaut.data.annotation.DateUpdated
import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import io.micronaut.data.annotation.TypeDef
import io.micronaut.data.model.DataType
import parking.domain.enums.SpotStatus
import java.math.BigDecimal
import java.time.Instant

@MappedEntity("parking_spots")
data class ParkingSpot(
    @field:Id
    val id: Long,

    @field:MappedProperty("sector_code")
    val sectorCode: String,

    val lat: BigDecimal,

    val lng: BigDecimal,

    @field:TypeDef(type = DataType.STRING)
    val status: SpotStatus = SpotStatus.AVAILABLE,

    @field:MappedProperty("occupied_license_plate")
    val occupiedLicensePlate: String? = null,

    @field:DateCreated
    @field:MappedProperty("created_at")
    val createdAt: Instant? = null,

    @field:DateUpdated
    @field:MappedProperty("updated_at")
    val updatedAt: Instant? = null
)
