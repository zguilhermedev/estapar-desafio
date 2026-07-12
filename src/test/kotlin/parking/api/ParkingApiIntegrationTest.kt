package parking.api

import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.MediaType
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import parking.api.dto.ErrorResponse
import parking.api.dto.RevenueResponse
import parking.api.dto.WebhookEventRequest
import parking.domain.ParkingSession
import parking.domain.ParkingSpot
import parking.domain.RevenueRecord
import parking.domain.Sector
import parking.domain.enums.EventType
import parking.domain.enums.SessionStatus
import parking.domain.enums.SpotStatus
import parking.repository.ParkingSessionRepository
import parking.repository.ParkingSpotRepository
import parking.repository.RevenueRecordRepository
import parking.repository.SectorRepository
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@MicronautTest(transactional = false)
class ParkingApiIntegrationTest {

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var sectorRepository: SectorRepository

    @Inject
    lateinit var parkingSpotRepository: ParkingSpotRepository

    @Inject
    lateinit var parkingSessionRepository: ParkingSessionRepository

    @Inject
    lateinit var revenueRecordRepository: RevenueRecordRepository

    @BeforeEach
    fun cleanBeforeTest() = cleanDatabase()

    @AfterEach
    fun cleanAfterTest() = cleanDatabase()

    @Test
    fun `processes complete parking flow and exposes its revenue`() {
        createSector()
        createSpot()

        postWebhook(
            WebhookEventRequest(
                licensePlate = "ZUL0001",
                entryTime = ENTRY_TIME,
                eventType = EventType.ENTRY
            )
        )
        postWebhook(
            WebhookEventRequest(
                licensePlate = "ZUL0001",
                lat = SPOT_LAT,
                lng = SPOT_LNG,
                eventType = EventType.PARKED
            )
        )

        val parkedSession = parkingSessionRepository
            .findByLicensePlateAndStatus("ZUL0001", SessionStatus.PARKED)
            .orElseThrow()
        assertEquals(BigDecimal("9.00"), parkedSession.pricePerHour)
        assertEquals(SpotStatus.OCCUPIED, parkingSpotRepository.findById(SPOT_ID).orElseThrow().status)

        postWebhook(
            WebhookEventRequest(
                licensePlate = "ZUL0001",
                exitTime = Instant.parse("2025-01-01T13:01:00Z"),
                eventType = EventType.EXIT
            )
        )

        val closedSession = parkingSessionRepository
            .findByLicensePlateAndStatus("ZUL0001", SessionStatus.CLOSED)
            .orElseThrow()
        assertNotNull(closedSession.exitTime)
        assertEquals(SpotStatus.AVAILABLE, parkingSpotRepository.findById(SPOT_ID).orElseThrow().status)
        assertEquals(1, revenueRecordRepository.count())

        val response = getRevenue("2025-01-01", "A")
        assertEquals(BigDecimal("18.00"), response.amount)
        assertEquals("BRL", response.currency)
        assertNotNull(response.timestamp)
    }

    @Test
    fun `filters revenue by sector and date and returns zero without records`() {
        createSector("A")
        createSector("B")
        createRevenue("AAA0001", "A", LocalDate.parse("2025-01-01"), "10.00")
        createRevenue("AAA0002", "A", LocalDate.parse("2025-01-02"), "20.00")
        createRevenue("BBB0001", "B", LocalDate.parse("2025-01-01"), "30.00")

        assertEquals(BigDecimal("10.00"), getRevenue("2025-01-01", "A").amount)
        assertEquals(BigDecimal("0.00"), getRevenue("2025-01-03", "A").amount)
    }

    @Test
    fun `rejects parking when sector is full`() {
        createSector(maxCapacity = 1)
        createSpot(
            id = 1,
            lat = BigDecimal("-23.561681"),
            lng = BigDecimal("-46.655981"),
            status = SpotStatus.OCCUPIED,
            occupiedLicensePlate = "OLD0001"
        )
        createSpot(id = 2, lat = SPOT_LAT, lng = SPOT_LNG)
        enterVehicle("NEW0001")

        val error = expectError(
            HttpStatus.CONFLICT,
            HttpRequest.POST(
                "/webhook",
                WebhookEventRequest(
                    licensePlate = "NEW0001",
                    lat = SPOT_LAT,
                    lng = SPOT_LNG,
                    eventType = EventType.PARKED
                )
            )
        )

        assertEquals("SECTOR_FULL", error.code)
        assertEquals(SpotStatus.AVAILABLE, parkingSpotRepository.findById(2).orElseThrow().status)
    }

    @Test
    fun `rejects parking in an occupied spot`() {
        createSector(maxCapacity = 2)
        createSpot(status = SpotStatus.OCCUPIED, occupiedLicensePlate = "OLD0001")
        enterVehicle("NEW0001")

        val error = expectError(
            HttpStatus.CONFLICT,
            HttpRequest.POST(
                "/webhook",
                WebhookEventRequest(
                    licensePlate = "NEW0001",
                    lat = SPOT_LAT,
                    lng = SPOT_LNG,
                    eventType = EventType.PARKED
                )
            )
        )

        assertEquals("PARKING_SPOT_OCCUPIED", error.code)
    }

    @Test
    fun `distinguishes invalid event state from unknown plate`() {
        enterVehicle("OPEN0001")

        val invalidState = expectError(
            HttpStatus.CONFLICT,
            HttpRequest.POST(
                "/webhook",
                WebhookEventRequest(
                    licensePlate = "OPEN0001",
                    exitTime = Instant.parse("2025-01-01T13:00:00Z"),
                    eventType = EventType.EXIT
                )
            )
        )
        assertEquals("INVALID_EVENT_STATE", invalidState.code)

        val unknownPlate = expectError(
            HttpStatus.NOT_FOUND,
            HttpRequest.POST(
                "/webhook",
                WebhookEventRequest(
                    licensePlate = "NONE0001",
                    exitTime = Instant.parse("2025-01-01T13:00:00Z"),
                    eventType = EventType.EXIT
                )
            )
        )
        assertEquals("PARKING_SESSION_NOT_FOUND", unknownPlate.code)
    }

    @Test
    fun `returns not found for unknown parking spot and sector`() {
        enterVehicle("NEW0001")

        val unknownSpot = expectError(
            HttpStatus.NOT_FOUND,
            HttpRequest.POST(
                "/webhook",
                WebhookEventRequest(
                    licensePlate = "NEW0001",
                    lat = SPOT_LAT,
                    lng = SPOT_LNG,
                    eventType = EventType.PARKED
                )
            )
        )
        assertEquals("PARKING_SPOT_NOT_FOUND", unknownSpot.code)

        val unknownSector = expectError(
            HttpStatus.NOT_FOUND,
            HttpRequest.GET<Any>("/revenue?date=2025-01-01&sector=NONE")
        )
        assertEquals("SECTOR_NOT_FOUND", unknownSector.code)
    }

    @Test
    fun `returns consistent errors for invalid HTTP input`() {
        val missingParameter = expectError(
            HttpStatus.BAD_REQUEST,
            HttpRequest.GET<Any>("/revenue?date=2025-01-01")
        )
        assertEquals("INVALID_REQUEST", missingParameter.code)
        assertEquals("/revenue", missingParameter.path)

        val invalidDate = expectError(
            HttpStatus.BAD_REQUEST,
            HttpRequest.GET<Any>("/revenue?date=not-a-date&sector=A")
        )
        assertEquals("INVALID_REQUEST", invalidDate.code)

        val malformedJson = expectError(
            HttpStatus.BAD_REQUEST,
            HttpRequest.POST("/webhook", "{\"license_plate\":")
                .contentType(MediaType.APPLICATION_JSON_TYPE)
        )
        assertEquals("INVALID_REQUEST", malformedJson.code)
        assertFalse(malformedJson.message.isBlank())
    }

    @Test
    fun `accepts simulator timestamp without UTC offset`() {
        val response = client.toBlocking().exchange(
            HttpRequest.POST(
                "/webhook",
                """{"license_plate":"SIM0001","entry_time":"2025-01-01T12:00:00","event_type":"ENTRY"}"""
            ).contentType(MediaType.APPLICATION_JSON_TYPE),
            String::class.java
        )

        assertEquals(HttpStatus.OK, response.status)
        val session = parkingSessionRepository
            .findByLicensePlateAndStatus("SIM0001", SessionStatus.OPEN)
            .orElseThrow()
        assertEquals(Instant.parse("2025-01-01T12:00:00Z"), session.entryTime)
    }

    private fun cleanDatabase() {
        revenueRecordRepository.deleteAll()
        parkingSessionRepository.deleteAll()
        parkingSpotRepository.deleteAll()
        sectorRepository.deleteAll()
    }

    private fun createSector(
        code: String = "A",
        maxCapacity: Int = 100
    ) {
        sectorRepository.save(
            Sector(
                code = code,
                basePrice = BigDecimal("10.00"),
                maxCapacity = maxCapacity
            )
        )
    }

    private fun createSpot(
        id: Long = SPOT_ID,
        lat: BigDecimal = SPOT_LAT,
        lng: BigDecimal = SPOT_LNG,
        status: SpotStatus = SpotStatus.AVAILABLE,
        occupiedLicensePlate: String? = null
    ) {
        parkingSpotRepository.save(
            ParkingSpot(
                id = id,
                sectorCode = "A",
                lat = lat,
                lng = lng,
                status = status,
                occupiedLicensePlate = occupiedLicensePlate
            )
        )
    }

    private fun enterVehicle(licensePlate: String) {
        postWebhook(
            WebhookEventRequest(
                licensePlate = licensePlate,
                entryTime = ENTRY_TIME,
                eventType = EventType.ENTRY
            )
        )
    }

    private fun createRevenue(
        licensePlate: String,
        sectorCode: String,
        date: LocalDate,
        amount: String
    ) {
        val session = parkingSessionRepository.save(
            ParkingSession(
                licensePlate = licensePlate,
                sectorCode = sectorCode,
                entryTime = date.atStartOfDay().toInstant(java.time.ZoneOffset.UTC),
                exitTime = date.atStartOfDay().plusHours(1).toInstant(java.time.ZoneOffset.UTC),
                status = SessionStatus.CLOSED
            )
        )
        revenueRecordRepository.save(
            RevenueRecord(
                parkingSessionId = checkNotNull(session.id),
                sectorCode = sectorCode,
                licensePlate = licensePlate,
                revenueDate = date,
                amount = BigDecimal(amount)
            )
        )
    }

    private fun postWebhook(request: WebhookEventRequest) {
        val response = client.toBlocking().exchange(
            HttpRequest.POST("/webhook", request),
            String::class.java
        )
        assertEquals(HttpStatus.OK, response.status)
    }

    private fun getRevenue(date: String, sector: String): RevenueResponse =
        client.toBlocking().retrieve(
            HttpRequest.GET<Any>("/revenue?date=$date&sector=$sector"),
            RevenueResponse::class.java
        )

    private fun expectError(
        expectedStatus: HttpStatus,
        request: HttpRequest<*>
    ): ErrorResponse {
        val exception = assertThrows(HttpClientResponseException::class.java) {
            client.toBlocking().exchange(request, ErrorResponse::class.java)
        }
        assertEquals(expectedStatus, exception.status)

        return exception.response.getBody(ErrorResponse::class.java).orElseThrow()
    }

    private companion object {
        const val SPOT_ID = 1L
        val ENTRY_TIME: Instant = Instant.parse("2025-01-01T12:00:00Z")
        val SPOT_LAT: BigDecimal = BigDecimal("-23.561684")
        val SPOT_LNG: BigDecimal = BigDecimal("-46.655981")
    }
}
