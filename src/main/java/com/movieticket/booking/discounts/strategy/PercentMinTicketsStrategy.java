package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PercentMinTicketsStrategy implements DiscountTypeStrategy {

    @Override
    public DiscountType getDiscountType() {
        return DiscountType.PERCENT_MIN_TICKETS;
    }

    @Override
    public BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode) {
        int minTickets = DiscountCalculationSupport.minTickets(discountCode);
        if (context.ticketCount() < minTickets) {
            throw new InvalidDiscountCodeException(
                    "Discount code requires at least " + minTickets + " tickets");
        }
        return DiscountCalculationSupport.percentOf(
                context.ticketSubtotal(),
                DiscountCalculationSupport.requirePercent(discountCode));
    }

    @Override
    public void validateCreateRequest(DiscountCodeCreateRequest request) {
        requirePositivePercent(request.getDiscountPercent());
        validateOptionalMinTickets(request.getMinTickets());
    }

    private void requirePositivePercent(BigDecimal percent) {
        if (percent == null || percent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("discountPercent is required for " + getDiscountType());
        }
    }

    private void validateOptionalMinTickets(Integer minTickets) {
        if (minTickets != null && minTickets < 1) {
            throw new ValidationException("minTickets must be at least 1");
        }
    }
}
