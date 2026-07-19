package com.movieticket.booking.booking;

import com.jayway.jsonpath.JsonPath;
import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.commonutil.enums.SeatType;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingHappyPathIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @EnumSource(PaymentGateway.class)
    @DisplayName("POST /v1/bookings succeeds for each payment gateway")
    void createBookingSucceedsForAllGateways(PaymentGateway gateway) throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-" + gateway.name(), data.showId(), data.seatId(), gateway.name(), "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.payment.gateway").value(gateway.name()))
                .andExpect(jsonPath("$.payment.status").value("SUCCESS"))
                .andExpect(jsonPath("$.payment.gatewayTxnId").exists())
                .andExpect(jsonPath("$.showId").value(data.showId()))
                .andExpect(jsonPath("$.seatId").value(data.seatId()));
    }

    @Test
    @DisplayName("POST /v1/bookings applies gold seat pricing")
    void createBookingAppliesGoldPricing() throws Exception {
        SeededData data = seedShowAndSeat(SeatType.GOLD);

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-premium", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(375.83))
                .andExpect(jsonPath("$.pricing.tier").value("GOLD"));
    }

    @Test
    @DisplayName("POST /v1/bookings applies standard seat pricing")
    void createBookingAppliesStandardPricing() throws Exception {
        SeededData data = seedShowAndSeat(SeatType.REGULAR);

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-standard", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(257.83))
                .andExpect(jsonPath("$.pricing.tier").value("REGULAR"))
                .andExpect(jsonPath("$.pricing.convenienceFee").value(18.50))
                .andExpect(jsonPath("$.pricing.gstOnTicket").value(36.0));
    }

    @Test
    @DisplayName("GET /v1/bookings/{id} returns all tickets for multi-seat booking")
    void getBookingByIdReturnsAllTickets() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();

        MvcResult created = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiSeatBookingJson("user-multi-get", data.showId(),
                                data.firstSeatId(), data.secondSeatId(), "PAYTM", "NONE", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tickets.length()").value(2))
                .andExpect(jsonPath("$.seatIds.length()").value(2))
                .andReturn();

        Number bookingId = JsonPath.read(created.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(get("/v1/bookings/{id}", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.ticketCount").value(2))
                .andExpect(jsonPath("$.tickets.length()").value(2))
                .andExpect(jsonPath("$.seatIds.length()").value(2))
                .andExpect(jsonPath("$.tickets[0].seatId").exists())
                .andExpect(jsonPath("$.tickets[0].seatLabel").exists())
                .andExpect(jsonPath("$.tickets[1].seatId").exists())
                .andExpect(jsonPath("$.tickets[1].seatLabel").exists());
    }

    @Test
    @DisplayName("GET /v1/bookings/{id} returns booking with payment info")
    void getBookingById() throws Exception {
        SeededData data = seedShowAndSeat();

        MvcResult created = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-get", data.showId(), data.seatId(), "BHIM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(created.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(get("/v1/bookings/{id}", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.payment.status").value("SUCCESS"));
    }

    @Test
    @DisplayName("GET /v1/bookings/{id}/payment returns payment details")
    void getPaymentByBookingId() throws Exception {
        SeededData data = seedShowAndSeat();

        MvcResult created = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-payment", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(created.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(get("/v1/bookings/{id}/payment", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.type").value("CHARGE"))
                .andExpect(jsonPath("$.paymentId").exists())
                .andExpect(jsonPath("$.gateway").value("PAYTM"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(257.83))
                .andExpect(jsonPath("$.gatewayTxnId").exists())
                .andExpect(jsonPath("$.processedAt").exists());
    }

    @Test
    @DisplayName("GET /v1/bookings/{id}/payment returns 404 for unknown booking")
    void getPaymentBookingNotFound() throws Exception {
        mockMvc.perform(get("/v1/bookings/{id}/payment", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Booking not found with id=999999"));
    }

    @Test
    @DisplayName("GET /v1/bookings/{id} returns 404 for unknown booking")
    void getBookingNotFound() throws Exception {
        mockMvc.perform(get("/v1/bookings/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Booking not found with id=999999"));
    }

    @Test
    @DisplayName("POST /v1/bookings returns correlation id on error responses")
    void errorResponseIncludesCorrelationId() throws Exception {
        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Correlation-Id", "trace-booking-err")
                        .content("""
                                {
                                  "userReference": "user-x",
                                  "showId": 999999,
                                  "seatId": 1,
                                  "paymentGateway": "PAYTM"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.correlationId").value("trace-booking-err"))
                .andExpect(jsonPath("$.path").value("/v1/bookings"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
