package com.movieticket.booking.pricing.pipeline;

import com.movieticket.booking.pricing.dto.PriceBreakdown;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class PricingPipeline {

    private static final Logger log = LoggerFactory.getLogger(PricingPipeline.class);

    private final List<PricingPipelineStep> steps;

    public PricingPipeline(List<PricingPipelineStep> steps) {
        this.steps = steps.stream()
                .sorted(Comparator.comparingInt(PricingPipelineStep::getOrder))
                .toList();
    }

    public PriceBreakdown execute(PricingCalculationContext context) {
        for (PricingPipelineStep step : steps) {
            log.debug("Pricing pipeline step={} showId={}", step.getClass().getSimpleName(), context.show().getId());
            step.apply(context);
        }
        return context.toPriceBreakdown();
    }
}
