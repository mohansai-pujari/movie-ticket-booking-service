package com.movieticket.booking.discounts.strategy;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class DiscountTypeStrategyFactory {

    private static final Logger log = LoggerFactory.getLogger(DiscountTypeStrategyFactory.class);

    private final Map<DiscountType, DiscountTypeStrategy> strategies;

    public DiscountTypeStrategyFactory(List<DiscountTypeStrategy> strategies) {
        this.strategies = strategies.stream()
                .collect(Collectors.toMap(DiscountTypeStrategy::getDiscountType, Function.identity()));
    }

    public DiscountTypeStrategy getStrategy(DiscountType type) {
        DiscountType resolved = type != null ? type : DiscountType.PERCENT_ON_TICKET;
        DiscountTypeStrategy strategy = strategies.get(resolved);
        if (strategy == null) {
            throw new InvalidDiscountCodeException("Unsupported discount type: " + resolved);
        }
        log.debug("Discount type strategy selected type={}", resolved);
        return strategy;
    }
}
