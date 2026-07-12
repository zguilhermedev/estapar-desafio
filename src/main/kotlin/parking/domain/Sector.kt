package parking.domain

import io.micronaut.data.annotation.DateCreated
import io.micronaut.data.annotation.DateUpdated
import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import java.math.BigDecimal
import java.time.Instant

@MappedEntity("sectors")
data class Sector(
    @field:Id
    val code: String,

    @field:MappedProperty("base_price")
    val basePrice: BigDecimal,

    @field:MappedProperty("max_capacity")
    val maxCapacity: Int,

    @field:DateCreated
    @field:MappedProperty("created_at")
    val createdAt: Instant? = null,

    @field:DateUpdated
    @field:MappedProperty("updated_at")
    val updatedAt: Instant? = null
)
