package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.commonutil.enums.DiscountType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DiscountTypesIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("FLAT_MIN_TICKETS applies when booking two seats")
    void flatMinTicketsOnTwoSeats() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        seedDiscountCode(buildCode("FLAT500", DiscountType.FLAT_MIN_TICKETS, null, new BigDecimal("500"), 2, null, null));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiSeatBookingJson("flat-user", data.showId(),
                                data.firstSeatId(), data.secondSeatId(), "PAYTM", "NONE", "FLAT500")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.discountType").value("FLAT_MIN_TICKETS"))
                .andExpect(jsonPath("$.pricing.ticketCount").value(2))
                .andExpect(jsonPath("$.pricing.discountAmount").value(400.0))
                .andExpect(jsonPath("$.pricing.ticketPriceAfterDiscount").value(0.0))
                .andExpect(jsonPath("$.pricing.convenienceFee").value(37.0));
    }

    @Test
    @DisplayName("FLAT_MIN_TICKETS rejected for single seat booking")
    void flatMinTicketsRejectedForOneSeat() throws Exception {
        SeededData data = seedShowAndSeat();
        seedDiscountCode(buildCode("FLAT500B", DiscountType.FLAT_MIN_TICKETS, null, new BigDecimal("500"), 2, null, null));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("flat-single", data.showId(), data.seatId(), "PAYTM", "NONE", "FLAT500B")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_DISCOUNT_CODE"));
    }

    @Test
    @DisplayName("PERCENT_MIN_TICKETS applies ten percent on two tickets")
    void percentMinTickets() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        seedDiscountCode(buildCode("PAIR10", DiscountType.PERCENT_MIN_TICKETS, new BigDecimal("10"), null, 2, null, null));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiSeatBookingJson("pair-user", data.showId(),
                                data.firstSeatId(), data.secondSeatId(), "PAYTM", "NONE", "PAIR10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.discountAmount").value(40.0))
                .andExpect(jsonPath("$.pricing.ticketPriceAfterDiscount").value(360.0));
    }

    @Test
    @DisplayName("FLAT_ON_TOTAL_BILL applies when ticket subtotal reaches threshold")
    void flatOnTotalBill() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        seedDiscountCode(buildCode("BILL100", DiscountType.FLAT_ON_TOTAL_BILL, null, new BigDecimal("100"), null,
                new BigDecimal("400"), null));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiSeatBookingJson("bill-user", data.showId(),
                                data.firstSeatId(), data.secondSeatId(), "PAYTM", "NONE", "BILL100")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.discountType").value("FLAT_ON_TOTAL_BILL"))
                .andExpect(jsonPath("$.pricing.discountAmount").value(100.0));
    }

    @Test
    @DisplayName("FREE_TICKETS waives two ticket prices on three-seat booking")
    void freeTwoTickets() throws Exception {
        ThreeSeatData data = seedShowWithThreeSeats();
        seedDiscountCode(buildCode("FREE2", DiscountType.FREE_TICKETS, null, null, null, null, 2));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userReference": "free-user",
                                  "showId": %d,
                                  "seatIds": [%d, %d, %d],
                                  "paymentGateway": "PAYTM",
                                  "simulateFailure": "NONE",
                                  "discountCode": "FREE2"
                                }
                                """.formatted(data.showId(), data.firstSeatId(), data.secondSeatId(), data.thirdSeatId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.discountType").value("FREE_TICKETS"))
                .andExpect(jsonPath("$.pricing.discountAmount").value(400.0))
                .andExpect(jsonPath("$.pricing.ticketPriceAfterDiscount").value(200.0));
    }

    private DiscountCode buildCode(String code, DiscountType type, BigDecimal percent, BigDecimal flat,
                                   Integer minTickets, BigDecimal minBill, Integer freeTickets) {
        DiscountCode discountCode = new DiscountCode();
        discountCode.setCode(code);
        discountCode.setDiscountType(type);
        discountCode.setDiscountPercent(percent);
        discountCode.setFlatAmount(flat);
        discountCode.setMinTickets(minTickets);
        discountCode.setMinBillAmount(minBill);
        discountCode.setFreeTicketCount(freeTickets);
        discountCode.setActive(true);
        return discountCode;
    }
}
