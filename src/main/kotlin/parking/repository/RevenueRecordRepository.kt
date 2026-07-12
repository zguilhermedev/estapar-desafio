package parking.repository

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import parking.domain.RevenueRecord
import java.math.BigDecimal
import java.time.LocalDate

@JdbcRepository(dialect = Dialect.MYSQL)
interface RevenueRecordRepository : CrudRepository<RevenueRecord, Long> {

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM revenue_records
        WHERE sector_code = :sectorCode
          AND revenue_date = :revenueDate
        """
    )
    fun sumAmountBySectorAndDate(
        sectorCode: String,
        revenueDate: LocalDate
    ): BigDecimal
}
