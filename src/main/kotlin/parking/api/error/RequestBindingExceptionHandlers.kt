package parking.api.error

import io.micronaut.context.annotation.Replaces
import io.micronaut.core.convert.exceptions.ConversionErrorException
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.server.exceptions.ConversionErrorHandler
import io.micronaut.http.server.exceptions.ExceptionHandler
import io.micronaut.http.server.exceptions.JsonExceptionHandler
import io.micronaut.http.server.exceptions.UnsatisfiedRouteHandler
import io.micronaut.json.JsonSyntaxException
import io.micronaut.web.router.exceptions.UnsatisfiedRouteException
import jakarta.inject.Singleton
import parking.api.dto.ErrorResponse
import parking.domain.exception.ParkingErrorCode

@Singleton
@Replaces(UnsatisfiedRouteHandler::class)
class MissingArgumentExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) : ExceptionHandler<UnsatisfiedRouteException, HttpResponse<ErrorResponse>> {

    override fun handle(
        request: HttpRequest<*>,
        exception: UnsatisfiedRouteException
    ): HttpResponse<ErrorResponse> = invalidRequest(request)

    private fun invalidRequest(request: HttpRequest<*>): HttpResponse<ErrorResponse> =
        errorResponseFactory.create(
            request,
            HttpStatus.BAD_REQUEST,
            ParkingErrorCode.INVALID_REQUEST,
            "Required request parameter is missing"
        )
}

@Singleton
@Replaces(ConversionErrorHandler::class)
class RequestConversionExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) : ExceptionHandler<ConversionErrorException, HttpResponse<ErrorResponse>> {

    override fun handle(
        request: HttpRequest<*>,
        exception: ConversionErrorException
    ): HttpResponse<ErrorResponse> = errorResponseFactory.create(
        request,
        HttpStatus.BAD_REQUEST,
        ParkingErrorCode.INVALID_REQUEST,
        "Request parameter has an invalid value"
    )
}

@Singleton
@Replaces(JsonExceptionHandler::class)
class RequestJsonExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) : ExceptionHandler<JsonSyntaxException, HttpResponse<ErrorResponse>> {

    override fun handle(
        request: HttpRequest<*>,
        exception: JsonSyntaxException
    ): HttpResponse<ErrorResponse> = errorResponseFactory.create(
        request,
        HttpStatus.BAD_REQUEST,
        ParkingErrorCode.INVALID_REQUEST,
        "Request body contains invalid JSON"
    )
}
