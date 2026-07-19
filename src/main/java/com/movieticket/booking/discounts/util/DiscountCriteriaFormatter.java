package com.movieticket.booking.discounts.util;

import com.movieticket.booking.discounts.entity.DiscountCode;
import org.springframework.util.StringUtils;

public final class DiscountCriteriaFormatter {

    private DiscountCriteriaFormatter() {
    }

    public static String resolveCriteria(DiscountCode code) {
        if (StringUtils.hasText(code.getCriteria())) {
            return code.getCriteria().trim();
        }
        return buildCriteria(code);
    }

    public static String buildCriteria(DiscountCode code) {
        return switch (code.getDiscountType()) {
            case PERCENT_ON_TICKET -> "Apply on any booking; discount applies to ticket subtotal only.";
            case FLAT_MIN_TICKETS -> "Buy at least " + minTickets(code)
                    + " tickets; flat ₹" + amount(code.getFlatAmount()) + " off ticket subtotal.";
            case FLAT_ON_TOTAL_BILL -> "Ticket subtotal must be at least ₹" + amount(code.getMinBillAmount())
                    + "; flat ₹" + amount(code.getFlatAmount()) + " off ticket subtotal.";
            case PERCENT_MIN_TICKETS -> "Buy at least " + minTickets(code)
                    + " tickets; " + percent(code.getDiscountPercent()) + "% off ticket subtotal.";
            case PERCENT_ON_TOTAL_BILL -> "Ticket subtotal must be at least ₹" + amount(code.getMinBillAmount())
                    + "; " + percent(code.getDiscountPercent()) + "% off ticket subtotal.";
            case FREE_TICKETS -> "Buy at least " + freeTickets(code)
                    + " tickets; cheapest " + freeTickets(code) + " ticket price(s) waived.";
        };
    }

    private static int minTickets(DiscountCode code) {
        return code.getMinTickets() != null ? code.getMinTickets() : 2;
    }

    private static int freeTickets(DiscountCode code) {
        return code.getFreeTicketCount() != null ? code.getFreeTicketCount() : 2;
    }

    private static String amount(java.math.BigDecimal value) {
        return value != null ? value.stripTrailingZeros().toPlainString() : "0";
    }

    private static String percent(java.math.BigDecimal value) {
        return value != null ? value.stripTrailingZeros().toPlainString() : "0";
    }
}
