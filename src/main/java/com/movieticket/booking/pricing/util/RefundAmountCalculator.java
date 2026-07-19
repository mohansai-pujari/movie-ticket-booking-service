package com.movieticket.booking.pricing.util;

import com.movieticket.booking.bookings.entity.Booking;

import java.math.BigDecimal;

public final class RefundAmountCalculator {

    private RefundAmountCalculator() {
    }

    /**
     * Refund covers ticket subtotal (after discount) + GST on ticket only.
     * Convenience fee and its GST are non-refundable.
     */
    public static BigDecimal calculateRefundableAmount(Booking booking) {
        return booking.getTicketPriceAfterDiscount().add(booking.getGstOnTicket());
    }
}
