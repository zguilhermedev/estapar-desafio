package parking.domain.exception

sealed class ParkingException(
    val code: ParkingErrorCode,
    message: String
) : RuntimeException(message)

class InvalidRequestException(
    code: ParkingErrorCode = ParkingErrorCode.INVALID_REQUEST,
    message: String
) : ParkingException(code, message)

class ResourceNotFoundException(
    code: ParkingErrorCode,
    message: String
) : ParkingException(code, message)

class BusinessConflictException(
    code: ParkingErrorCode,
    message: String
) : ParkingException(code, message)
