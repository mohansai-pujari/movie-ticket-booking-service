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
public class FlatMinTicketsStrategy implements DiscountTypeStrategy {

    @Override
    public DiscountType getDiscountType() {
        return DiscountType.FLAT_MIN_TICKETS;
    }

    @Override
    public BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode) {
        int minTickets = DiscountCalculationSupport.minTickets(discountCode);
        if (context.ticketCount() < minTickets) {
            throw new InvalidDiscountCodeException(
                    "Discount code requires at least " + minTickets + " tickets");
        }
        return DiscountCalculationSupport.capAt(
                context.ticketSubtotal(),
                DiscountCalculationSupport.requireFlat(discountCode));
    }

    @Override
    public void validateCreateRequest(DiscountCodeCreateRequest request) {
        requirePositiveFlat(request.getFlatAmount());
        validateOptionalMinTickets(request.getMinTickets());
    }

    private void requirePositiveFlat(BigDecimal flat) {
        if (flat == null || flat.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("flatAmount is required for " + getDiscountType());
        }
    }

    private void validateOptionalMinTickets(Integer minTickets) {
        if (minTickets != null && minTickets < 1) {
            throw new ValidationException("minTickets must be at least 1");
        }
    }
}
