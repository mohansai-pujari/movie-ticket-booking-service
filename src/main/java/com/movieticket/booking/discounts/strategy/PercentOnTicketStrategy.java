package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PercentOnTicketStrategy implements DiscountTypeStrategy {

    @Override
    public DiscountType getDiscountType() {
        return DiscountType.PERCENT_ON_TICKET;
    }

    @Override
    public BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode) {
        return DiscountCalculationSupport.percentOf(
                context.ticketSubtotal(),
                DiscountCalculationSupport.requirePercent(discountCode));
    }

    @Override
    public void validateCreateRequest(DiscountCodeCreateRequest request) {
        requirePositivePercent(request.getDiscountPercent());
    }

    private void requirePositivePercent(BigDecimal percent) {
        if (percent == null || percent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("discountPercent is required for " + getDiscountType());
        }
    }
}
