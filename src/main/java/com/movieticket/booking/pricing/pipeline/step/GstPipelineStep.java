package com.movieticket.booking.pricing.pipeline.step;

import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipelineStep;
import com.movieticket.booking.pricing.pipeline.PricingPipelineSupport;
import org.springframework.stereotype.Component;

@Component
public class GstPipelineStep implements PricingPipelineStep {

    private final PricingProperties pricingProperties;

    public GstPipelineStep(PricingProperties pricingProperties) {
        this.pricingProperties = pricingProperties;
    }

    @Override
    public int getOrder() {
        return ORDER_GST;
    }

    @Override
    public void apply(PricingCalculationContext context) {
        context.setGstOnTicket(PricingPipelineSupport.percentOf(
                context.ticketAfterDiscount(), pricingProperties.getGstPercentOnTicket()));
        context.setGstOnConvenienceFee(PricingPipelineSupport.percentOf(
                context.convenienceTotal(), pricingProperties.getGstPercentOnConvenienceFee()));
    }
}
