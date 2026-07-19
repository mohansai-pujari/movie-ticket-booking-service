package com.movieticket.booking.commonutil.constant;
import java.math.BigDecimal;

public final class BookingConstants {

    public static final BigDecimal PREMIUM_SEAT_MULTIPLIER = new BigDecimal("1.5");
    public static final BigDecimal STANDARD_SEAT_MULTIPLIER = BigDecimal.ONE;

    private BookingConstants() {
    }
}
