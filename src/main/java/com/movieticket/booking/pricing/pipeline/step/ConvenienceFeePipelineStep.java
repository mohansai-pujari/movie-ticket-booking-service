package com.movieticket.booking.pricing.pipeline.step;

import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipelineStep;
import com.movieticket.booking.pricing.pipeline.PricingPipelineSupport;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ConvenienceFeePipelineStep implements PricingPipelineStep {

    private final PricingProperties pricingProperties;

    public ConvenienceFeePipelineStep(PricingProperties pricingProperties) {
        this.pricingProperties = pricingProperties;
    }

    @Override
    public int getOrder() {
        return ORDER_CONVENIENCE_FEE;
    }

    @Override
    public void apply(PricingCalculationContext context) {
        BigDecimal conveniencePerTicket = PricingPipelineSupport.money(pricingProperties.getConvenienceFeePerTicket());
        BigDecimal convenienceTotal = conveniencePerTicket.multiply(new BigDecimal(context.ticketCount()));
        context.setConvenienceTotal(PricingPipelineSupport.money(convenienceTotal));
    }
}
