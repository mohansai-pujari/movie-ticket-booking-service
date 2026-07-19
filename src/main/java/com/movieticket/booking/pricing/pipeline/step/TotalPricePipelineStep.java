package com.movieticket.booking.pricing.pipeline.step;

import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipelineStep;
import com.movieticket.booking.pricing.pipeline.PricingPipelineSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TotalPricePipelineStep implements PricingPipelineStep {

    private static final Logger log = LoggerFactory.getLogger(TotalPricePipelineStep.class);

    @Override
    public int getOrder() {
        return ORDER_TOTAL;
    }

    @Override
    public void apply(PricingCalculationContext context) {
        var totalPrice = context.ticketAfterDiscount()
                .add(context.convenienceTotal())
                .add(context.gstOnTicket())
                .add(context.gstOnConvenienceFee());
        context.setTotalPrice(PricingPipelineSupport.money(totalPrice));
        log.debug("Price calculated showId={} ticketCount={} totalPrice={} discountAmount={} weekendSurge={}",
                context.show().getId(), context.ticketCount(), context.totalPrice(),
                context.discountAmount(), context.weekendSurgeApplied());
    }
}
