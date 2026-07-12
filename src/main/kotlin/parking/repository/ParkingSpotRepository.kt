package parking.repository

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import parking.domain.ParkingSpot
import parking.domain.enums.SpotStatus
import java.math.BigDecimal
import java.util.Optional

@JdbcRepository(dialect = Dialect.MYSQL)
interface ParkingSpotRepository : CrudRepository<ParkingSpot, Long> {

    fun findByLatAndLng(lat: BigDecimal, lng: BigDecimal): Optional<ParkingSpot>

    fun countBySectorCodeAndStatus(sectorCode: String, status: SpotStatus): Long

    override fun <S : ParkingSpot> update(entity: S): S
}
