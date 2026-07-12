package parking.api.error

import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.server.exceptions.ExceptionHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory
import parking.api.dto.ErrorResponse
import parking.domain.exception.ParkingErrorCode

@Singleton
class UnexpectedStateExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) : ExceptionHandler<IllegalStateException, HttpResponse<ErrorResponse>> {

    override fun handle(
        request: HttpRequest<*>,
        exception: IllegalStateException
    ): HttpResponse<ErrorResponse> {
        LOG.error(
            "Unexpected application state while processing {} {}",
            request.method,
            request.path,
            exception
        )

        return errorResponseFactory.create(
            request,
            HttpStatus.INTERNAL_SERVER_ERROR,
            ParkingErrorCode.INTERNAL_ERROR,
            "Unexpected internal error"
        )
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(UnexpectedStateExceptionHandler::class.java)
    }
}
