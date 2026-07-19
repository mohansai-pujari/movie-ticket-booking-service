package com.movieticket.booking.discounts.service;

import com.movieticket.booking.discounts.dao.DiscountCodeDao;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.strategy.DiscountTypeStrategy;
import com.movieticket.booking.discounts.strategy.DiscountTypeStrategyFactory;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class DiscountCodeServiceImpl implements DiscountCodeService {

    private static final Logger log = LoggerFactory.getLogger(DiscountCodeServiceImpl.class);

    private final DiscountCodeDao discountCodeDao;
    private final DiscountTypeStrategyFactory discountTypeStrategyFactory;

    public DiscountCodeServiceImpl(DiscountCodeDao discountCodeDao,
                                   DiscountTypeStrategyFactory discountTypeStrategyFactory) {
        this.discountCodeDao = discountCodeDao;
        this.discountTypeStrategyFactory = discountTypeStrategyFactory;
    }

    @Override
    public DiscountCode resolveActiveCode(String discountCode) {
        if (!StringUtils.hasText(discountCode)) {
            return null;
        }
        DiscountCode code = discountCodeDao.findByCodeIgnoreCase(discountCode.trim())
                .orElseThrow(() -> new InvalidDiscountCodeException(
                        "Discount code is invalid or not found: " + discountCode));

        if (!code.isActive()) {
            throw new InvalidDiscountCodeException("Discount code is not active: " + discountCode);
        }

        LocalDateTime now = LocalDateTime.now();
        if (code.getValidFrom() != null && now.isBefore(code.getValidFrom())) {
            throw new InvalidDiscountCodeException("Discount code is not yet valid: " + discountCode);
        }
        if (code.getValidTo() != null && now.isAfter(code.getValidTo())) {
            throw new InvalidDiscountCodeException("Discount code has expired: " + discountCode);
        }
        log.debug("Discount code resolved code={} type={}", code.getCode(), code.getDiscountType());
        return code;
    }

    @Override
    public BigDecimal calculateDiscountAmount(DiscountCalculationContext context, DiscountCode discountCode) {
        if (discountCode == null) {
            return BigDecimal.ZERO;
        }

        DiscountTypeStrategy strategy = discountTypeStrategyFactory.getStrategy(discountCode.getDiscountType());
        BigDecimal discountAmount = strategy.calculate(context, discountCode);
        if (discountAmount.compareTo(BigDecimal.ZERO) > 0) {
            log.debug("Discount applied code={} type={} amount={}",
                    discountCode.getCode(), strategy.getDiscountType(), discountAmount);
        }
        return discountAmount;
    }
}
