package parking.api

import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import io.micronaut.scheduling.annotation.ExecuteOn
import io.micronaut.scheduling.TaskExecutors
import parking.api.dto.WebhookEventRequest
import parking.service.ParkingEventService

@Controller("/webhook")
@ExecuteOn(TaskExecutors.IO)
class WebhookController(
    private val parkingEventService: ParkingEventService
) {

    @Post
    fun receive(@Body request: WebhookEventRequest): HttpResponse<Unit> {
        parkingEventService.process(request)
        return HttpResponse.ok()
    }
}
