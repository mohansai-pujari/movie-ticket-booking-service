package com.movieticket.booking.pricing.pipeline.step;

import com.movieticket.booking.discounts.service.DiscountCalculationContext;
import com.movieticket.booking.discounts.service.DiscountCodeService;
import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipelineStep;
import com.movieticket.booking.pricing.pipeline.PricingPipelineSupport;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DiscountPipelineStep implements PricingPipelineStep {

    private final DiscountCodeService discountCodeService;

    public DiscountPipelineStep(DiscountCodeService discountCodeService) {
        this.discountCodeService = discountCodeService;
    }

    @Override
    public int getOrder() {
        return ORDER_DISCOUNT;
    }

    @Override
    public void apply(PricingCalculationContext context) {
        BigDecimal discountAmount = PricingPipelineSupport.zeroMoney();
        if (context.applyDiscountCode()) {
            DiscountCalculationContext discountContext = new DiscountCalculationContext(
                    context.ticketSubtotal(), context.ticketUnitPrices(), context.ticketCount());
            discountAmount = discountCodeService.calculateDiscountAmount(discountContext, context.discountCode());
        }

        BigDecimal ticketAfterDiscount = context.ticketSubtotal()
                .subtract(discountAmount.min(context.ticketSubtotal()))
                .max(BigDecimal.ZERO);

        context.setDiscountAmount(PricingPipelineSupport.money(discountAmount));
        context.setTicketAfterDiscount(PricingPipelineSupport.money(ticketAfterDiscount));
    }
}
