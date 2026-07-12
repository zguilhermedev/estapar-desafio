package parking.simulator

import com.fasterxml.jackson.annotation.JsonProperty
import io.micronaut.serde.annotation.Serdeable
import java.math.BigDecimal

@Serdeable
data class GarageConfigurationResponse(
    val garage: List<GarageSectorResponse>,
    val spots: List<GarageSpotResponse>
)

@Serdeable
data class GarageSectorResponse(
    val sector: String,
    @field:JsonProperty("base_price")
    val basePrice: BigDecimal,
    @field:JsonProperty("max_capacity")
    val maxCapacity: Int
)

@Serdeable
data class GarageSpotResponse(
    val id: Long,
    val sector: String,
    val lat: BigDecimal,
    val lng: BigDecimal
)
