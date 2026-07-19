package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import com.movieticket.booking.discounts.entity.DiscountCode;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class DiscountCalculationSupport {

    static final int MONEY_SCALE = 2;
    static final int DEFAULT_MIN_TICKETS = 2;
    static final int DEFAULT_FREE_TICKETS = 2;

    private DiscountCalculationSupport() {
    }

    static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return amount.multiply(percent)
                .divide(new BigDecimal("100"), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal capAt(BigDecimal cap, BigDecimal value) {
        return value.min(cap).max(BigDecimal.ZERO).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroMoney() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    static int minTickets(DiscountCode discountCode) {
        return discountCode.getMinTickets() != null ? discountCode.getMinTickets() : DEFAULT_MIN_TICKETS;
    }

    static BigDecimal requirePercent(DiscountCode discountCode) {
        if (discountCode.getDiscountPercent() == null) {
            throw new InvalidDiscountCodeException("Discount code is missing discount percent configuration");
        }
        return discountCode.getDiscountPercent();
    }

    static BigDecimal requireFlat(DiscountCode discountCode) {
        if (discountCode.getFlatAmount() == null) {
            throw new InvalidDiscountCodeException("Discount code is missing flat amount configuration");
        }
        return discountCode.getFlatAmount();
    }

    static BigDecimal requireMinBill(DiscountCode discountCode) {
        if (discountCode.getMinBillAmount() == null) {
            throw new InvalidDiscountCodeException("Discount code is missing minimum bill amount configuration");
        }
        return discountCode.getMinBillAmount();
    }
}
