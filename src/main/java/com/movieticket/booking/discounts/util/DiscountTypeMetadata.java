package com.movieticket.booking.discounts.util;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.discounts.entity.DiscountCode;

import java.math.BigDecimal;

public final class DiscountTypeMetadata {

    private DiscountTypeMetadata() {
    }

    public static String label(DiscountType type) {
        return switch (type) {
            case PERCENT_ON_TICKET -> "Percent off ticket";
            case FLAT_MIN_TICKETS -> "Flat off (minimum tickets)";
            case FLAT_ON_TOTAL_BILL -> "Flat off (minimum bill)";
            case PERCENT_MIN_TICKETS -> "Percent off (minimum tickets)";
            case PERCENT_ON_TOTAL_BILL -> "Percent off (minimum bill)";
            case FREE_TICKETS -> "Free tickets";
        };
    }

    public static String voucherCategory(DiscountType type) {
        return switch (type) {
            case PERCENT_ON_TICKET, PERCENT_MIN_TICKETS, PERCENT_ON_TOTAL_BILL -> "PERCENT";
            case FLAT_MIN_TICKETS, FLAT_ON_TOTAL_BILL -> "FLAT";
            case FREE_TICKETS -> "FREE";
        };
    }

    public static String benefitSummary(DiscountCode code) {
        return switch (code.getDiscountType()) {
            case PERCENT_ON_TICKET, PERCENT_MIN_TICKETS, PERCENT_ON_TOTAL_BILL ->
                    stripZeros(code.getDiscountPercent()) + "% off ticket subtotal";
            case FLAT_MIN_TICKETS, FLAT_ON_TOTAL_BILL ->
                    "₹" + stripZeros(code.getFlatAmount()) + " off ticket subtotal";
            case FREE_TICKETS -> {
                int free = code.getFreeTicketCount() != null ? code.getFreeTicketCount() : 2;
                yield free + " free ticket(s) (cheapest seats waived)";
            }
        };
    }

    private static String stripZeros(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }
}
