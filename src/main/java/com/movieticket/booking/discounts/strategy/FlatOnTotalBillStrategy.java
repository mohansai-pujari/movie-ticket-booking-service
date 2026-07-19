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
public class FlatOnTotalBillStrategy implements DiscountTypeStrategy {

    @Override
    public DiscountType getDiscountType() {
        return DiscountType.FLAT_ON_TOTAL_BILL;
    }

    @Override
    public BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode) {
        BigDecimal ticketBill = context.ticketSubtotal();
        BigDecimal minBill = DiscountCalculationSupport.requireMinBill(discountCode);
        if (ticketBill.compareTo(minBill) < 0) {
            throw new InvalidDiscountCodeException(
                    "Discount code requires minimum ticket subtotal of " + minBill);
        }
        return DiscountCalculationSupport.capAt(ticketBill, DiscountCalculationSupport.requireFlat(discountCode));
    }

    @Override
    public void validateCreateRequest(DiscountCodeCreateRequest request) {
        requirePositiveFlat(request.getFlatAmount());
        validateOptionalMinBill(request.getMinBillAmount());
    }

    private void requirePositiveFlat(BigDecimal flat) {
        if (flat == null || flat.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("flatAmount is required for " + getDiscountType());
        }
    }

    private void validateOptionalMinBill(BigDecimal minBillAmount) {
        if (minBillAmount != null && minBillAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("minBillAmount must be greater than zero");
        }
    }
}
