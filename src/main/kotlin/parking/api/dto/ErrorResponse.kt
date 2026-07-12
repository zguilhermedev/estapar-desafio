package parking.api.dto

import io.micronaut.serde.annotation.Serdeable
import java.time.Instant

@Serdeable
data class ErrorResponse(
    val status: Int,
    val code: String,
    val message: String,
    val path: String,
    val timestamp: Instant
)
