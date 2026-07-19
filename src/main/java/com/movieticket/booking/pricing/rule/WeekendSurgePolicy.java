package com.movieticket.booking.pricing.rule;

import com.movieticket.booking.pricing.config.PricingProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;

@Component
public class WeekendSurgePolicy {

    private static final int MONEY_SCALE = 2;

    public boolean isApplicable(LocalDateTime showStartTime, boolean dynamicPricingEnabled) {
        if (!dynamicPricingEnabled) {
            return false;
        }
        DayOfWeek day = showStartTime.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public BigDecimal surgePercent(boolean applicable, PricingProperties pricingProperties) {
        return applicable
                ? pricingProperties.getWeekendSurgePercent()
                : BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
