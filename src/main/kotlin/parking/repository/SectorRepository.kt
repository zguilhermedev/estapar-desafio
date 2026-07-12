package parking.repository

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import parking.domain.Sector

@JdbcRepository(dialect = Dialect.MYSQL)
interface SectorRepository : CrudRepository<Sector, String> {

    override fun <S : Sector> update(entity: S): S
}
