package com.movieticket.booking.pricing.pipeline.step;

import com.movieticket.booking.commonutil.enums.PricingTier;
import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipelineStep;
import com.movieticket.booking.pricing.pipeline.PricingPipelineSupport;
import com.movieticket.booking.pricing.rule.PricingTierResolver;
import com.movieticket.booking.pricing.rule.SeatTicketPriceCalculator;
import com.movieticket.booking.pricing.rule.WeekendSurgePolicy;
import com.movieticket.booking.seats.entity.Seat;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class TicketSubtotalPipelineStep implements PricingPipelineStep {

    private final PricingProperties pricingProperties;
    private final WeekendSurgePolicy weekendSurgePolicy;
    private final SeatTicketPriceCalculator seatTicketPriceCalculator;
    private final PricingTierResolver pricingTierResolver;

    public TicketSubtotalPipelineStep(PricingProperties pricingProperties,
                                        WeekendSurgePolicy weekendSurgePolicy,
                                        SeatTicketPriceCalculator seatTicketPriceCalculator,
                                        PricingTierResolver pricingTierResolver) {
        this.pricingProperties = pricingProperties;
        this.weekendSurgePolicy = weekendSurgePolicy;
        this.seatTicketPriceCalculator = seatTicketPriceCalculator;
        this.pricingTierResolver = pricingTierResolver;
    }

    @Override
    public int getOrder() {
        return ORDER_TICKET_SUBTOTAL;
    }

    @Override
    public void apply(PricingCalculationContext context) {
        boolean surgeApplicable = weekendSurgePolicy.isApplicable(
                context.show().getStartTime(),
                context.show().getTheater().isDynamicPricingEnabled());
        BigDecimal surgePercent = weekendSurgePolicy.surgePercent(surgeApplicable, pricingProperties);

        List<BigDecimal> ticketUnitPrices = new ArrayList<>();
        PricingTier dominantTier = PricingTier.REGULAR;
        boolean anySurgeEligibleSeat = false;

        for (Seat seat : context.seats()) {
            SeatTicketPriceCalculator.TicketLine line = seatTicketPriceCalculator.price(
                    seat, surgeApplicable, surgePercent, pricingTierResolver);
            ticketUnitPrices.add(line.ticketPrice());
            dominantTier = pricingTierResolver.maxTier(dominantTier, line.tier());
            if (seat.getSeatType().isSurgeEligible()) {
                anySurgeEligibleSeat = true;
            }
        }

        BigDecimal ticketSubtotal = ticketUnitPrices.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        context.setTicketUnitPrices(ticketUnitPrices);
        context.setTicketSubtotal(PricingPipelineSupport.money(ticketSubtotal));
        context.setDominantTier(dominantTier);
        context.setTierMultiplier(pricingTierResolver.multiplier(dominantTier, pricingProperties));
        context.setWeekendSurgeApplied(surgeApplicable && anySurgeEligibleSeat);
        context.setWeekendSurgePercent(surgePercent);
    }
}
