package parking.api.error

import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.server.exceptions.ExceptionHandler
import jakarta.inject.Singleton
import parking.api.dto.ErrorResponse
import parking.domain.exception.BusinessConflictException
import parking.domain.exception.InvalidRequestException
import parking.domain.exception.ParkingException
import parking.domain.exception.ResourceNotFoundException

@Singleton
class ParkingExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) : ExceptionHandler<ParkingException, HttpResponse<ErrorResponse>> {

    override fun handle(
        request: HttpRequest<*>,
        exception: ParkingException
    ): HttpResponse<ErrorResponse> {
        val status = when (exception) {
            is InvalidRequestException -> HttpStatus.BAD_REQUEST
            is ResourceNotFoundException -> HttpStatus.NOT_FOUND
            is BusinessConflictException -> HttpStatus.CONFLICT
        }

        return errorResponseFactory.create(
            request,
            status,
            exception.code,
            exception.message ?: status.reason
        )
    }
}
