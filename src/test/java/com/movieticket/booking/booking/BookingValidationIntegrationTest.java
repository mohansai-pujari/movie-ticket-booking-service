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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingValidationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("POST /v1/bookings returns 400 when userReference is blank")
    void rejectsBlankUserReference() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userReference": "",
                                  "showId": %d,
                                  "seatId": %d,
                                  "paymentGateway": "PAYTM"
                                }
                                """.formatted(data.showId(), data.seatId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 400 when showId is missing")
    void rejectsMissingShowId() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userReference": "user-val",
                                  "seatId": %d,
                                  "paymentGateway": "PAYTM"
                                }
                                """.formatted(data.seatId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 400 for invalid payment gateway enum")
    void rejectsInvalidPaymentGatewayEnum() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userReference": "user-val",
                                  "showId": %d,
                                  "seatId": %d,
                                  "paymentGateway": "PAYPAL"
                                }
                                """.formatted(data.showId(), data.seatId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Malformed request body or invalid enum value"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 400 for malformed JSON body")
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 404 when show does not exist")
    void rejectsUnknownShow() throws Exception {
        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-val", 999999L, 1L, "PAYTM", "NONE")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Show not found with id=999999"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 404 when seat does not exist")
    void rejectsUnknownSeat() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-val", data.showId(), 999999L, "PAYTM", "NONE")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Seat not found with id=999999"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 422 when show already started")
    void rejectsShowAlreadyStarted() throws Exception {
        SeededData data = seedShowAndSeat();
        setShowStartTime(data.showId(), LocalDateTime.now().minusMinutes(5));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-val", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("SHOW_ALREADY_STARTED"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 400 when seat belongs to different theater")
    void rejectsSeatFromDifferentTheater() throws Exception {
        SeededData data = seedShowAndSeat();
        Long foreignSeatId = seedSeatInDifferentTheater();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-val", data.showId(), foreignSeatId, "PAYTM", "NONE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_SEAT_FOR_SHOW"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns 409 when seat is already booked")
    void rejectsDoubleBookingSameSeat() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-first", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-second", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SEAT_UNAVAILABLE"));
    }
}
