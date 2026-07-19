package com.movieticket.booking.pricing.rule;

import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.commonutil.enums.PricingTier;
import com.movieticket.booking.commonutil.enums.SeatType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PricingTierResolver {

    public PricingTier mapTier(SeatType seatType) {
        return switch (seatType) {
            case GOLD -> PricingTier.GOLD;
            case PLATINUM -> PricingTier.PLATINUM;
            case REGULAR -> PricingTier.REGULAR;
        };
    }

    public PricingTier maxTier(PricingTier current, PricingTier candidate) {
        return candidate.ordinal() > current.ordinal() ? candidate : current;
    }

    public BigDecimal multiplier(PricingTier tier, PricingProperties pricingProperties) {
        return switch (tier) {
            case GOLD, PLATINUM -> pricingProperties.getPremiumSeatMultiplier();
            case REGULAR -> pricingProperties.getRegularSeatMultiplier();
        };
    }
}
