package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.seats.dao.ShowSeatDao;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingPaymentFailureIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingDao bookingDao;

    @Autowired
    private ShowSeatDao showSeatDao;

    static Stream<Arguments> paymentFailureScenarios() {
        return Stream.of(
                Arguments.of(PaymentFailureScenario.DECLINED, PaymentGateway.RAZORPAY, "CARD_DECLINED", "Mock: payment declined"),
                Arguments.of(PaymentFailureScenario.TIMEOUT, PaymentGateway.PAYTM, "GATEWAY_TIMEOUT", "Mock: gateway timeout"),
                Arguments.of(PaymentFailureScenario.INSUFFICIENT_FUNDS, PaymentGateway.RAZORPAY, "INSUFFICIENT_FUNDS", "Mock: insufficient funds"),
                Arguments.of(PaymentFailureScenario.INSUFFICIENT_FUNDS, PaymentGateway.PAYTM, "LOW_BALANCE", "Mock: insufficient wallet balance"),
                Arguments.of(PaymentFailureScenario.INSUFFICIENT_FUNDS, PaymentGateway.BHIM, "INSUFFICIENT_BALANCE", "Mock: insufficient UPI balance"),
                Arguments.of(PaymentFailureScenario.GATEWAY_DOWN, PaymentGateway.RAZORPAY, "GATEWAY_DOWN", "Mock: gateway unavailable"),
                Arguments.of(PaymentFailureScenario.INVALID_VPA, PaymentGateway.BHIM, "INVALID_VPA", "Mock: invalid UPI VPA"),
                Arguments.of(PaymentFailureScenario.LIMIT_EXCEEDED, PaymentGateway.PAYTM, "TXN_LIMIT_EXCEEDED", "Mock: wallet limit exceeded"),
                Arguments.of(PaymentFailureScenario.DUPLICATE, PaymentGateway.RAZORPAY, "DUPLICATE_PAYMENT", "Mock: duplicate transaction")
        );
    }

    @ParameterizedTest(name = "{0} via {1} returns 402 with code {2}")
    @MethodSource("paymentFailureScenarios")
    @DisplayName("POST /v1/bookings handles mock payment failure scenarios")
    void paymentFailureScenariosReturn402AndPersistState(PaymentFailureScenario scenario,
                                                           PaymentGateway gateway,
                                                           String expectedFailureCode,
                                                           String expectedMessage) throws Exception {
        SeededData data = seedShowAndSeat();
        String userRef = "pay-fail-" + scenario.name() + "-" + gateway.name();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(userRef, data.showId(), data.seatId(), gateway.name(), scenario.name())))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"))
                .andExpect(jsonPath("$.message").value(expectedMessage));

        assertThat(bookingDao.findAll().stream()
                .filter(booking -> userRef.equals(booking.getUserReference()))
                .toList())
                .hasSize(1)
                .first()
                .satisfies(booking -> assertThat(booking.getStatus()).isEqualTo(BookingStatus.PAYMENT_FAILED));

        assertThat(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()))
                .isPresent()
                .get()
                .satisfies(showSeat -> assertThat(showSeat.getStatus()).isEqualTo(ShowSeatStatus.AVAILABLE));
    }

    @Test
    @DisplayName("After payment failure the same seat can be booked again")
    void seatAvailableAfterPaymentFailure() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-fail-then-success", data.showId(), data.seatId(), "RAZORPAY", "DECLINED")))
                .andExpect(status().isPaymentRequired());

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("user-fail-then-success-2", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.seatId == %d)].status".formatted(data.seatId())).value("BOOKED"));
    }
}
