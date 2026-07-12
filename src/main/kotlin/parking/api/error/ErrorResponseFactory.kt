package parking.api.error

import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import jakarta.inject.Singleton
import parking.api.dto.ErrorResponse
import parking.domain.exception.ParkingErrorCode
import java.time.Instant

@Singleton
class ErrorResponseFactory {

    fun create(
        request: HttpRequest<*>,
        status: HttpStatus,
        code: ParkingErrorCode,
        message: String
    ): HttpResponse<ErrorResponse> = HttpResponse.status<ErrorResponse>(status).body(
        ErrorResponse(
            status = status.code,
            code = code.name,
            message = message,
            path = request.path,
            timestamp = Instant.now()
        )
    )
}
