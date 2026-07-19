package com.movieticket.booking.booking;

import com.jayway.jsonpath.JsonPath;
import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.bookings.dao.BookingDao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingIdempotencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingDao bookingDao;

    @Test
    @DisplayName("POST /v1/bookings replays same response for duplicate Idempotency-Key")
    void replaysExistingBookingForSameIdempotencyKey() throws Exception {
        SeededData data = seedShowAndSeat();
        String body = bookingRequestJson("user-idem", data.showId(), data.seatId(), "PAYTM", "NONE");

        MvcResult first = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-replay-001")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        Number bookingId = JsonPath.read(first.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-replay-001")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        assertThat(bookingDao.findByIdempotencyKey("idem-replay-001")).isPresent();
        assertThat(bookingDao.findAll().stream()
                .filter(booking -> "idem-replay-001".equals(booking.getIdempotencyKey()))
                .count()).isEqualTo(1);
    }

    @Test
    @DisplayName("POST /v1/bookings returns 400 when Idempotency-Key reused with different payload")
    void rejectsIdempotencyKeyWithDifferentPayload() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        String firstBody = bookingRequestJson("user-idem-a", data.showId(), data.firstSeatId(), "PAYTM", "NONE");

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-mismatch-001")
                        .content(firstBody))
                .andExpect(status().isCreated());

        String mismatchedBody = bookingRequestJson("user-idem-a", data.showId(), data.secondSeatId(), "PAYTM", "NONE");

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-mismatch-001")
                        .content(mismatchedBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Idempotency-Key was already used with different booking parameters"));
    }

    @Test
    @DisplayName("POST /v1/bookings works without Idempotency-Key header")
    void bookingWorksWithoutIdempotencyKey() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-no-idem", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("POST /v1/bookings replays failed payment booking for same Idempotency-Key")
    void replaysPaymentFailedBookingForSameKey() throws Exception {
        SeededData data = seedShowAndSeat();
        String body = bookingRequestJson("user-idem-fail", data.showId(), data.seatId(), "RAZORPAY", "DECLINED");

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-fail-001")
                        .content(body))
                .andExpect(status().isPaymentRequired());

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "idem-fail-001")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
    }
}
