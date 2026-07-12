package parking.repository

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import parking.domain.ParkingSession
import parking.domain.enums.SessionStatus
import java.util.Optional

@JdbcRepository(dialect = Dialect.MYSQL)
interface ParkingSessionRepository : CrudRepository<ParkingSession, Long> {

    fun findByLicensePlateAndStatus(
        licensePlate: String,
        status: SessionStatus
    ): Optional<ParkingSession>

    override fun <S : ParkingSession> update(entity: S): S
}
