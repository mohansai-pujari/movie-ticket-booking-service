package com.movieticket.booking.booking;

import com.jayway.jsonpath.JsonPath;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingCancellationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("DELETE /v1/bookings/{id} cancels with refund when theater allows cancellation")
    void cancelBookingWithRefund() throws Exception {
        SeededData data = seedCancellableShowAndSeat();
        enableCancellation(data.theaterId());
        String user = "cancel-user";

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(delete("/v1/bookings/{id}", bookingId).param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundInvoice.type").value("REFUND"))
                .andExpect(jsonPath("$.refundAmount").value(236.00))
                .andExpect(jsonPath("$.refundInvoice.totalAmount").value(236.00));

        mockMvc.perform(get("/v1/bookings/{id}/payment", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("CHARGE"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(257.83));

        mockMvc.perform(get("/v1/bookings/{id}/payment", bookingId).param("type", "REFUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("REFUND"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(236.00))
                .andExpect(jsonPath("$.originalPaymentId").exists())
                .andExpect(jsonPath("$.gatewayTxnId").value("refund_paytm_mock_" + bookingId));
    }

    @Test
    @DisplayName("DELETE /v1/bookings/{id} returns 422 when theater cancellation disabled")
    void cancellationDisabledForTheater() throws Exception {
        SeededData data = seedShowAndSeat();
        String user = "cancel-disabled";

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(delete("/v1/bookings/{id}", bookingId).param("userReference", user))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("CANCELLATION_NOT_ENABLED"));
    }

    @Test
    @DisplayName("DELETE /v1/bookings/{id} returns 422 when inside cancellation window")
    void cancellationWindowClosed() throws Exception {
        SeededData data = seedCancellableShowAndSeat();
        enableCancellation(data.theaterId());
        setShowStartTime(data.showId(), LocalDateTime.now().plusHours(2));
        String user = "cancel-late";

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(delete("/v1/bookings/{id}", bookingId).param("userReference", user))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("CANCELLATION_WINDOW_CLOSED"));
    }

    @Test
    @DisplayName("DELETE /v1/bookings/{id} returns 403 for wrong user reference")
    void unauthorizedCancellation() throws Exception {
        SeededData data = seedCancellableShowAndSeat();
        enableCancellation(data.theaterId());

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("owner-user", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(delete("/v1/bookings/{id}", bookingId).param("userReference", "other-user"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED_BOOKING_ACCESS"));
    }
}
