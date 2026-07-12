package parking.api.dto

import com.fasterxml.jackson.annotation.JsonProperty
import io.micronaut.serde.annotation.Serdeable
import parking.api.serde.FlexibleInstantDeserializer
import parking.domain.enums.EventType
import java.math.BigDecimal
import java.time.Instant

@Serdeable
data class WebhookEventRequest(
    @field:JsonProperty("license_plate")
    val licensePlate: String,

    @field:JsonProperty("entry_time")
    @field:Serdeable.Deserializable(using = FlexibleInstantDeserializer::class)
    val entryTime: Instant? = null,

    @field:JsonProperty("exit_time")
    @field:Serdeable.Deserializable(using = FlexibleInstantDeserializer::class)
    val exitTime: Instant? = null,

    val lat: BigDecimal? = null,

    val lng: BigDecimal? = null,

    @field:JsonProperty("event_type")
    val eventType: EventType
)
