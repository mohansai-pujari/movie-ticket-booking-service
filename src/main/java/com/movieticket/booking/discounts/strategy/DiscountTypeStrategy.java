package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;

import java.math.BigDecimal;

public interface DiscountTypeStrategy {

    DiscountType getDiscountType();

    BigDecimal calculate(DiscountCalculationContext context, DiscountCode discountCode);

    void validateCreateRequest(DiscountCodeCreateRequest request);
}
