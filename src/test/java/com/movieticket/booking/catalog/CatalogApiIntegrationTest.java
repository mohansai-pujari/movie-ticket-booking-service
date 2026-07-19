package com.movieticket.booking.catalog;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.commonutil.enums.SeatType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CatalogApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /actuator/health returns UP")
    void actuatorHealthReturnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("GET /v1/movies echoes correlation id header")
    void catalogEchoesCorrelationId() throws Exception {
        seedShowAndSeat();
        mockMvc.perform(get("/v1/movies").param("city", "Mumbai").header("X-Correlation-Id", "trace-catalog-001"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "trace-catalog-001"));
    }

    @Test
    @DisplayName("GET /v1/movies?city= returns seeded movie list")
    void listMoviesReturnsSeededMovie() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/movies").param("city", "Mumbai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].title".formatted(data.movieId())).exists());
    }

    @Test
    @DisplayName("GET /v1/movies/{id} returns movie details")
    void getMovieById() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/movies/{id}", data.movieId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(data.movieId()))
                .andExpect(jsonPath("$.title").exists())
                .andExpect(jsonPath("$.durationMinutes").value(120))
                .andExpect(jsonPath("$.genre").value("Action"));
    }

    @Test
    @DisplayName("GET /v1/movies/{id} returns 404 for unknown movie")
    void getMovieNotFound() throws Exception {
        mockMvc.perform(get("/v1/movies/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Movie not found with id=999999"));
    }

    @Test
    @DisplayName("GET /v1/shows?city= returns all showtimes")
    void listAllShows() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows").param("city", "Mumbai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].movieId".formatted(data.showId())).value(data.movieId().intValue()));
    }

    @Test
    @DisplayName("GET /v1/shows?city=&movieId= filters by movie")
    void listShowsFilteredByMovie() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows").param("city", "Mumbai").param("movieId", String.valueOf(data.movieId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].movieId".formatted(data.showId())).value(data.movieId().intValue()));
    }

    @Test
    @DisplayName("GET /v1/shows?city=&movieId= returns empty list when no matches")
    void listShowsFilteredByUnknownMovie() throws Exception {
        mockMvc.perform(get("/v1/shows").param("city", "Mumbai").param("movieId", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("GET /v1/shows/{id} returns show details")
    void getShowById() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows/{id}", data.showId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(data.showId()))
                .andExpect(jsonPath("$.movieId").value(data.movieId()))
                .andExpect(jsonPath("$.theaterId").value(data.theaterId()))
                .andExpect(jsonPath("$.price").value(200.0));
    }

    @Test
    @DisplayName("GET /v1/shows/{id} returns 404 for unknown show")
    void getShowNotFound() throws Exception {
        mockMvc.perform(get("/v1/shows/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /v1/shows/{id}/seats lazy-initializes and returns seat map")
    void getShowSeatsInitializesAndReturnsMap() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.seatId == %d)].status".formatted(data.seatId())).value("AVAILABLE"))
                .andExpect(jsonPath("$[?(@.seatId == %d)].seatCategory".formatted(data.seatId())).value("REGULAR"))
                .andExpect(jsonPath("$[?(@.seatId == %d)].rowLabel".formatted(data.seatId())).value("A"));
    }

    @Test
    @DisplayName("GET /v1/shows/{id}/seats returns gold seat category")
    void getShowSeatsIncludesGoldCategory() throws Exception {
        SeededData data = seedShowAndSeat(SeatType.GOLD);

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.seatId == %d)].seatCategory".formatted(data.seatId())).value("GOLD"));
    }

    @Test
    @DisplayName("GET /v1/shows/{id}/seats returns 404 for unknown show")
    void getShowSeatsNotFound() throws Exception {
        mockMvc.perform(get("/v1/shows/{id}/seats", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
    }
}
