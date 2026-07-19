package com.movieticket.booking.pricing.rule;

import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.commonutil.enums.PricingTier;
import com.movieticket.booking.seats.entity.Seat;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class SeatTicketPriceCalculator {

    private static final int MONEY_SCALE = 2;

    public TicketLine price(Seat seat, boolean weekendSurgeApplied, BigDecimal weekendSurgePercent,
                            PricingTierResolver tierResolver) {
        PricingTier tier = tierResolver.mapTier(seat.getSeatType());
        BigDecimal ticketPrice = seat.getBasePrice().setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        if (weekendSurgeApplied && seat.getSeatType().isSurgeEligible()) {
            BigDecimal surgeMultiplier = BigDecimal.ONE.add(
                    weekendSurgePercent.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
            ticketPrice = ticketPrice.multiply(surgeMultiplier).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        return new TicketLine(tier, ticketPrice);
    }

    public record TicketLine(PricingTier tier, BigDecimal ticketPrice) {
    }
}
