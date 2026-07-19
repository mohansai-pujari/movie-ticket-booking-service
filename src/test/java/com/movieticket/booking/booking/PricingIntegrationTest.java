package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.commonutil.enums.SeatType;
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
class PricingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Booking response includes full pricing breakdown with fees and GST")
    void bookingIncludesPricingBreakdown() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("pricing-user", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.tier").value("REGULAR"))
                .andExpect(jsonPath("$.pricing.ticketPriceAfterDiscount").value(200.0))
                .andExpect(jsonPath("$.pricing.convenienceFee").value(18.50))
                .andExpect(jsonPath("$.pricing.gstOnTicket").value(36.0))
                .andExpect(jsonPath("$.pricing.gstOnConvenienceFee").value(3.33))
                .andExpect(jsonPath("$.totalPrice").value(257.83));
    }

    @Test
    @DisplayName("Weekend dynamic pricing surge applies to gold seats at theater level")
    void weekendDynamicPricingSurge() throws Exception {
        SeededData data = seedShowAndSeat(SeatType.GOLD, nextSaturdayAt(18));
        enableDynamicPricing(data.theaterId());

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("weekend-user", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.weekendSurgeApplied").value(true))
                .andExpect(jsonPath("$.pricing.ticketPriceBeforeDiscount").value(450.0))
                .andExpect(jsonPath("$.totalPrice").value(552.83));
    }

    @Test
    @DisplayName("Discount code reduces payable total")
    void discountCodeReducesTotal() throws Exception {
        SeededData data = seedShowAndSeat();
        seedDiscountCode("SAVE10", new BigDecimal("10"));

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("discount-user", data.showId(), data.seatId(), "PAYTM", "NONE", "SAVE10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.discountCode").value("SAVE10"))
                .andExpect(jsonPath("$.pricing.discountAmount").value(20.0))
                .andExpect(jsonPath("$.totalPrice").value(234.23));
    }

    @Test
    @DisplayName("Invalid discount code returns 400")
    void invalidDiscountCodeRejected() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("bad-discount", data.showId(), data.seatId(), "PAYTM", "NONE", "UNKNOWN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_DISCOUNT_CODE"));
    }

    @Test
    @DisplayName("Gold tier with weekend surge stacks multipliers on ticket only")
    void goldWithWeekendSurge() throws Exception {
        SeededData data = seedShowAndSeat(SeatType.GOLD, nextSaturdayAt(20));
        enableDynamicPricing(data.theaterId());

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("premium-weekend", data.showId(), data.seatId(), "BHIM", "NONE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricing.tier").value("GOLD"))
                .andExpect(jsonPath("$.pricing.ticketPriceBeforeDiscount").value(450.0))
                .andExpect(jsonPath("$.totalPrice").value(552.83));
    }
}
