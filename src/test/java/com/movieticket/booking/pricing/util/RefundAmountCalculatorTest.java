package com.movieticket.booking.pricing.util;

import com.movieticket.booking.bookings.entity.Booking;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RefundAmountCalculatorTest {

    @Test
    @DisplayName("Refundable amount is ticket after discount plus ticket GST only")
    void calculatesRefundableExcludingConvenienceFee() {
        Booking booking = new Booking();
        booking.setTicketPriceAfterDiscount(new BigDecimal("200.00"));
        booking.setGstOnTicket(new BigDecimal("36.00"));
        booking.setConvenienceFee(new BigDecimal("18.50"));
        booking.setGstOnConvenienceFee(new BigDecimal("3.33"));
        booking.setTotalPrice(new BigDecimal("257.83"));

        assertThat(RefundAmountCalculator.calculateRefundableAmount(booking))
                .isEqualByComparingTo("236.00");
    }
}
