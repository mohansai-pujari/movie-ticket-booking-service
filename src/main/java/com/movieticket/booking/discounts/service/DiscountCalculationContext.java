package com.movieticket.booking.discounts.service;
import java.math.BigDecimal;
import java.util.List;

public record DiscountCalculationContext(
        BigDecimal ticketSubtotal,
        List<BigDecimal> ticketUnitPrices,
        int ticketCount) {
}
