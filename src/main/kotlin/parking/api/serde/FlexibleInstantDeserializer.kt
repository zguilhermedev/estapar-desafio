package parking.api.serde

import io.micronaut.core.type.Argument
import io.micronaut.serde.Decoder
import io.micronaut.serde.Deserializer
import jakarta.inject.Singleton
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

@Singleton
class FlexibleInstantDeserializer : Deserializer<Instant> {

    override fun deserialize(
        decoder: Decoder,
        context: Deserializer.DecoderContext,
        type: Argument<in Instant>
    ): Instant {
        val value = decoder.decodeString()

        return runCatching { Instant.parse(value) }
            .getOrElse { LocalDateTime.parse(value).toInstant(ZoneOffset.UTC) }
    }
}
