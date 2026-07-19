package com.movieticket.booking.pricing.pipeline;

public interface PricingPipelineStep {

    int ORDER_TICKET_SUBTOTAL = 10;
    int ORDER_DISCOUNT = 20;
    int ORDER_CONVENIENCE_FEE = 30;
    int ORDER_GST = 40;
    int ORDER_TOTAL = 50;
    int ORDER_BREAKDOWN = 60;

    int getOrder();

    void apply(PricingCalculationContext context);
}
