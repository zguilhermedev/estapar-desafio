package parking.api

import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.QueryValue
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import parking.api.dto.RevenueResponse
import parking.service.RevenueService
import java.time.LocalDate

@Controller("/revenue")
@ExecuteOn(TaskExecutors.IO)
class RevenueController(
    private val revenueService: RevenueService
) {

    @Get
    fun getRevenue(
        @QueryValue date: LocalDate,
        @QueryValue sector: String
    ): HttpResponse<RevenueResponse> = HttpResponse.ok(
        revenueService.getRevenue(date, sector)
    )
}
