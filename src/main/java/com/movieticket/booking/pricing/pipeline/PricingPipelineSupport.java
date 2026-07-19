package com.movieticket.booking.pricing.pipeline;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PricingPipelineSupport {

    static final int MONEY_SCALE = 2;

    private PricingPipelineSupport() {
    }

    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return amount.multiply(percent)
                .divide(new BigDecimal("100"), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal zeroMoney() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
