package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class FreeTicketsStrategy implements DiscountTypeStrategy {

    @Override
    public DiscountType getDiscountType() {
        return DiscountType.FREE_TICKETS;
    }

    @Override
    public BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode) {
        int freeTickets = discountCode.getFreeTicketCount() != null
                ? discountCode.getFreeTicketCount()
                : DiscountCalculationSupport.DEFAULT_FREE_TICKETS;
        if (context.ticketCount() < freeTickets) {
            throw new InvalidDiscountCodeException(
                    "Discount code requires at least " + freeTickets + " tickets");
        }
        List<BigDecimal> sorted = new ArrayList<>(context.ticketUnitPrices());
        sorted.sort(Comparator.naturalOrder());
        BigDecimal discount = BigDecimal.ZERO;
        int ticketsToFree = Math.min(freeTickets, sorted.size());
        for (int i = 0; i < ticketsToFree; i++) {
            discount = discount.add(sorted.get(i));
        }
        return DiscountCalculationSupport.capAt(
                context.ticketSubtotal(),
                discount.setScale(DiscountCalculationSupport.MONEY_SCALE, RoundingMode.HALF_UP));
    }

    @Override
    public void validateCreateRequest(DiscountCodeCreateRequest request) {
        if (request.getFreeTicketCount() != null && request.getFreeTicketCount() < 1) {
            throw new ValidationException("freeTicketCount must be at least 1");
        }
    }
}
