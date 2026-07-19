package com.movieticket.booking.discounts.util;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.discounts.entity.DiscountCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DiscountCriteriaFormatterTest {

    @Test
    @DisplayName("buildCriteria generates min-tickets text for FLAT_MIN_TICKETS")
    void flatMinTicketsCriteria() {
        DiscountCode code = new DiscountCode();
        code.setDiscountType(DiscountType.FLAT_MIN_TICKETS);
        code.setFlatAmount(new java.math.BigDecimal("500"));
        code.setMinTickets(2);

        assertThat(DiscountCriteriaFormatter.buildCriteria(code))
                .contains("2 tickets")
                .contains("500");
    }

    @Test
    @DisplayName("resolveCriteria prefers stored criteria over generated")
    void storedCriteriaWins() {
        DiscountCode code = new DiscountCode();
        code.setDiscountType(DiscountType.PERCENT_ON_TICKET);
        code.setDiscountPercent(new java.math.BigDecimal("10"));
        code.setCriteria("Custom promo rules apply.");

        assertThat(DiscountCriteriaFormatter.resolveCriteria(code)).isEqualTo("Custom promo rules apply.");
    }
}
