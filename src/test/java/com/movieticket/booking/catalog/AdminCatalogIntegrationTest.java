package com.movieticket.booking.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieticket.booking.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminCatalogIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /v1/movies creates movie and GET returns it")
    void createMovie() throws Exception {
        String body = """
                {
                  "title": "Inception",
                  "durationMinutes": 148,
                  "genre": "Sci-Fi",
                  "rating": "PG-13"
                }
                """;

        mockMvc.perform(post("/v1/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Inception"))
                .andExpect(jsonPath("$.durationMinutes").value(148));
    }

    @Test
    @DisplayName("POST /v1/shows creates showtime linked to movie, theater, and screen")
    void createShow() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();

        String showBody = """
                {
                  "movieId": %d,
                  "theaterId": %d,
                  "screenId": %d,
                  "startTime": "%s"
                }
                """.formatted(setup.movieId(), setup.theaterId(), setup.screenId(),
                LocalDateTime.now().plusDays(2).withSecond(0).withNano(0));

        mockMvc.perform(post("/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.movieId").value(setup.movieId()))
                .andExpect(jsonPath("$.theaterId").value(setup.theaterId()))
                .andExpect(jsonPath("$.screenId").value(setup.screenId()))
                .andExpect(jsonPath("$.price").value(150.0));
    }

    @Test
    @DisplayName("POST /v1/shows returns 400 when startTime is in the past")
    void createShowRejectsPastStartTime() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();

        String showBody = """
                {
                  "movieId": %d,
                  "theaterId": %d,
                  "screenId": %d,
                  "startTime": "%s"
                }
                """.formatted(setup.movieId(), setup.theaterId(), setup.screenId(),
                LocalDateTime.now().minusHours(1));

        mockMvc.perform(post("/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /v1/shows returns 409 when screen schedule conflicts")
    void createShowRejectsScheduleConflict() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();
        LocalDateTime firstStart = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);

        createShowViaApi(setup, firstStart);

        LocalDateTime conflictingStart = firstStart.plusHours(1);
        mockMvc.perform(post("/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody(setup, conflictingStart)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SCREEN_SCHEDULE_CONFLICT"));
    }

    @Test
    @DisplayName("POST /v1/shows allows show after prior blocked window ends")
    void createShowAllowsNonOverlappingSlot() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();
        LocalDateTime firstStart = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);

        createShowViaApi(setup, firstStart);

        LocalDateTime secondStart = firstStart.plusMinutes(130);
        mockMvc.perform(post("/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody(setup, secondStart)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startTime").exists());
    }

    @Test
    @DisplayName("PUT /v1/shows/{id} returns 409 when update causes schedule conflict")
    void updateShowRejectsScheduleConflict() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();
        LocalDateTime firstStart = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime secondStart = firstStart.plusMinutes(130);

        createShowViaApi(setup, firstStart);
        long secondShowId = createShowViaApi(setup, secondStart);

        LocalDateTime conflictingUpdate = firstStart.plusHours(1);
        mockMvc.perform(put("/v1/shows/{id}", secondShowId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody(setup, conflictingUpdate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SCREEN_SCHEDULE_CONFLICT"));
    }

    @Test
    @DisplayName("PUT /v1/shows/{id} updates show when schedule remains free")
    void updateShowSuccess() throws Exception {
        CatalogSetup setup = seedCatalogViaApi();
        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(15).withMinute(0).withSecond(0).withNano(0);
        long showId = createShowViaApi(setup, start);

        LocalDateTime updatedStart = start.plusHours(2);
        mockMvc.perform(put("/v1/shows/{id}", showId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody(setup, updatedStart)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(showId))
                .andExpect(jsonPath("$.startTime").value(
                        updatedStart.withSecond(0).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
    }

    @Test
    @DisplayName("POST /v1/discount-codes creates coupon and GET lists it")
    void createDiscountCode() throws Exception {
        String body = """
                {
                  "code": "admnsave10",
                  "discountType": "PERCENT_ON_TICKET",
                  "discountPercent": 10,
                  "description": "Admin test coupon — 10% off tickets",
                  "criteria": "Test catalog entry for integration tests."
                }
                """;

        mockMvc.perform(post("/v1/discount-codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.code").value("ADMNSAVE10"))
                .andExpect(jsonPath("$.discountType").value("PERCENT_ON_TICKET"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.criteria").exists());

        mockMvc.perform(get("/v1/discount-codes/catalog?active=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'ADMNSAVE10')].description").exists())
                .andExpect(jsonPath("$[?(@.code == 'ADMNSAVE10')].voucherTypeLabel").exists())
                .andExpect(jsonPath("$[?(@.code == 'ADMNSAVE10')].criteria").exists())
                .andExpect(jsonPath("$[?(@.code == 'ADMNSAVE10')].benefitSummary").exists());

        mockMvc.perform(get("/v1/discount-codes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'ADMNSAVE10')]").exists());
    }

    @Test
    @DisplayName("POST /v1/discount-codes returns 400 when code already exists")
    void createDiscountCodeRejectsDuplicate() throws Exception {
        String body = """
                {
                  "code": "DUPCODE",
                  "discountType": "PERCENT_ON_TICKET",
                  "discountPercent": 5
                }
                """;

        mockMvc.perform(post("/v1/discount-codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/discount-codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Discount code already exists: DUPCODE"));
    }

    private CatalogSetup seedCatalogViaApi() throws Exception {
        MvcResult movieResult = mockMvc.perform(post("/v1/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Catalog Movie",
                                  "durationMinutes": 120,
                                  "genre": "Action"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long movieId = objectMapper.readTree(movieResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult theaterResult = mockMvc.perform(post("/v1/theaters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Admin Test Theater",
                                  "address": "Test City",
                                  "city": "Mumbai",
                                  "theaterType": "SINGLE_SCREEN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode theater = objectMapper.readTree(theaterResult.getResponse().getContentAsString());
        long theaterId = theater.get("id").asLong();
        long screenId = theater.get("screens").get(0).get("id").asLong();

        mockMvc.perform(post("/v1/theaters/{theaterId}/screens/{screenId}/seats/bulk", theaterId, screenId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "totalSeats": 6,
                                  "categories": [
                                    {
                                      "category": "REGULAR",
                                      "seatCount": 6,
                                      "price": 150,
                                      "rows": ["a1-a6"]
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated());

        return new CatalogSetup(movieId, theaterId, screenId);
    }

    private long createShowViaApi(CatalogSetup setup, LocalDateTime startTime) throws Exception {
        MvcResult result = mockMvc.perform(post("/v1/shows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(showBody(setup, startTime)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String showBody(CatalogSetup setup, LocalDateTime startTime) {
        return """
                {
                  "movieId": %d,
                  "theaterId": %d,
                  "screenId": %d,
                  "startTime": "%s"
                }
                """.formatted(setup.movieId(), setup.theaterId(), setup.screenId(), startTime);
    }

    private record CatalogSetup(long movieId, long theaterId, long screenId) {
    }
}
