package com.movieticket.booking.catalog;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.commonutil.enums.SeatType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CatalogDiscoveryIntegrationTest extends AbstractIntegrationTest {

    private static final String CITY = "Mumbai";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /v1/movies without city returns 400")
    void listMoviesRequiresCity() throws Exception {
        mockMvc.perform(get("/v1/movies"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("GET /v1/movies?city= returns movies with shows in city")
    void listMoviesByCity() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/movies").param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].title".formatted(data.movieId())).exists());
    }

    @Test
    @DisplayName("GET /v1/theaters?city= lists theaters in city")
    void listTheatersByCity() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/theaters").param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].city".formatted(data.theaterId())).value(CITY));
    }

    @Test
    @DisplayName("GET /v1/shows?city=&screenId=&date= filters showtimes")
    void searchShowsByScreenAndDate() throws Exception {
        SeededData data = seedShowAndSeat();
        LocalDate showDate = LocalDate.now();

        mockMvc.perform(get("/v1/shows")
                        .param("city", CITY)
                        .param("screenId", String.valueOf(data.screenId()))
                        .param("date", showDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].screenId".formatted(data.showId())).value(data.screenId().intValue()));
    }

    @Test
    @DisplayName("GET /v1/theaters/{id}/schedule?city=&date= groups shows by screen")
    void theaterScheduleByDate() throws Exception {
        SeededData data = seedShowAndSeat();
        LocalDate showDate = LocalDate.now();

        mockMvc.perform(get("/v1/theaters/{id}/schedule", data.theaterId())
                        .param("city", CITY)
                        .param("date", showDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theaterId").value(data.theaterId()))
                .andExpect(jsonPath("$.city").value(CITY))
                .andExpect(jsonPath("$.screens[0].shows[0].id").value(data.showId()));
    }

    @Test
    @DisplayName("GET /v1/theaters/{id}/schedule without date defaults to today")
    void theaterScheduleDefaultsToToday() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/theaters/{id}/schedule", data.theaterId())
                        .param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.screens[0].shows[0].id").value(data.showId()));
    }

    @Test
    @DisplayName("GET /v1/shows?city= without date returns only today's showtimes")
    void searchShowsDefaultsToToday() throws Exception {
        SeededData todayShow = seedShowAndSeat();
        SeededData tomorrowShow = seedShowAndSeat(
                SeatType.REGULAR,
                LocalDateTime.now().plusDays(1).withHour(18).withMinute(0).withSecond(0).withNano(0));

        mockMvc.perform(get("/v1/shows").param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(todayShow.showId())).exists())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(tomorrowShow.showId())).doesNotExist());
    }

    @Test
    @DisplayName("GET /v1/shows returns showDate and dayOfWeek for surge testing")
    void showResponseIncludesDateAndDay() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows")
                        .param("city", CITY)
                        .param("screenId", String.valueOf(data.screenId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].showDate".formatted(data.showId())).exists())
                .andExpect(jsonPath("$[?(@.id == %d)].dayOfWeek".formatted(data.showId())).exists());
    }

    @Test
    @DisplayName("GET /v1/movies/{id}?city= returns todayShows and upcomingShows")
    void movieDetailWithShowtimes() throws Exception {
        SeededData todayShow = seedShowAndSeat();
        SeededData tomorrowShow = seedShowAndSeat(
                SeatType.REGULAR,
                LocalDateTime.now().plusDays(1).withHour(18).withMinute(0).withSecond(0).withNano(0));

        mockMvc.perform(get("/v1/movies/{id}", todayShow.movieId())
                        .param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todayShows[?(@.id == %d)]".formatted(todayShow.showId())).exists())
                .andExpect(jsonPath("$.upcomingShows[?(@.id == %d)]".formatted(tomorrowShow.showId())).doesNotExist());

        mockMvc.perform(get("/v1/movies/{id}", tomorrowShow.movieId())
                        .param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upcomingShows[?(@.id == %d)]".formatted(tomorrowShow.showId())).exists());
    }

    @Test
    @DisplayName("GET /v1/theaters/{id}/schedule groups multiple movies on same screen same day")
    void theaterScheduleListsMultipleMoviesSameScreen() throws Exception {
        LocalDate showDate = LocalDate.now();
        SeededData base = seedShowAndSeat(SeatType.REGULAR, showDate.atTime(10, 0));
        seedAdditionalShowOnSameScreen(base, showDate.atTime(14, 0));

        mockMvc.perform(get("/v1/theaters/{id}/schedule", base.theaterId())
                        .param("city", CITY)
                        .param("date", showDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.screens[0].shows.length()").value(2))
                .andExpect(jsonPath("$.screens[0].shows[0].showDate").value(showDate.toString()))
                .andExpect(jsonPath("$.screens[0].shows[0].dayOfWeek").exists());
    }

    @Test
    @DisplayName("GET /v1/screens?city= lists screens in city")
    void listScreensByCity() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/screens").param("city", CITY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].theaterId".formatted(data.screenId())).value(data.theaterId().intValue()));
    }
}
