package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserBookingsIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /v1/bookings?eventFilter=upcomingevents includes all seat labels per booking")
    void upcomingEventsIncludesAllSeatLabels() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        String user = "list-multi-seat-user";

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiSeatBookingJson(user, data.showId(),
                                data.firstSeatId(), data.secondSeatId(), "PAYTM", "NONE", null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/bookings")
                        .param("userReference", user)
                        .param("eventFilter", "upcomingevents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.length()").value(1))
                .andExpect(jsonPath("$.bookings[0].seatLabel").value("A1, A2"))
                .andExpect(jsonPath("$.bookings[0].tickets").doesNotExist());
    }

    @Test
    @DisplayName("GET /v1/bookings?eventFilter=upcomingevents returns future confirmed bookings")
    void upcomingEventsFilter() throws Exception {
        SeededData upcoming = seedShowAndSeat();
        String user = "list-upcoming-user";

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, upcoming.showId(), upcoming.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/bookings")
                        .param("userReference", user)
                        .param("eventFilter", "upcomingevents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventFilter").value("upcomingevents"))
                .andExpect(jsonPath("$.bookings.length()").value(1))
                .andExpect(jsonPath("$.bookings[0].movieTitle").exists());
    }

    @Test
    @DisplayName("GET /v1/bookings default returns ongoing in-progress events only")
    void ongoingEventsDefault() throws Exception {
        SeededData ongoing = seedShowAndSeat();
        String user = "list-ongoing-user";

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, ongoing.showId(), ongoing.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated());

        setShowStartTime(ongoing.showId(), LocalDateTime.now().minusMinutes(30));

        mockMvc.perform(get("/v1/bookings").param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventFilter").value("ongoing"))
                .andExpect(jsonPath("$.bookings.length()").value(1));

        TwoSeatData future = seedShowWithTwoSeats();
        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, future.showId(), future.secondSeatId(), "BHIM", "NONE")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/bookings").param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.length()").value(1));
    }

    @Test
    @DisplayName("GET /v1/bookings default excludes ended shows")
    void excludesEndedShowsFromOngoing() throws Exception {
        SeededData ended = seedShowAndSeat();
        String user = "list-ended-user";

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, ended.showId(), ended.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated());

        setShowStartTime(ended.showId(), LocalDateTime.now().minusHours(5));

        mockMvc.perform(get("/v1/bookings").param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.length()").value(0));
    }
}
