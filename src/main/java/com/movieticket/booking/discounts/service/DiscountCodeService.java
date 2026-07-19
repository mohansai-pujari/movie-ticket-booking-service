package com.movieticket.booking.discounts.service;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;

import java.math.BigDecimal;

public interface DiscountCodeService {

    DiscountCode resolveActiveCode(String discountCode);

    BigDecimal calculateDiscountAmount(DiscountCalculationContext context, DiscountCode discountCode);
}
