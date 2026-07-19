package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.exception.InvalidPaymentGatewayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PaymentGatewayFactory {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayFactory.class);

    private final Map<PaymentGateway, PaymentGatewayStrategy> strategies;

    public PaymentGatewayFactory(List<PaymentGatewayStrategy> strategies) {
        this.strategies = strategies.stream()
                .collect(Collectors.toMap(PaymentGatewayStrategy::getGateway, Function.identity()));
    }

    public PaymentGatewayStrategy getStrategy(PaymentGateway gateway) {
        PaymentGatewayStrategy strategy = strategies.get(gateway);
        if (strategy == null) {
            throw new InvalidPaymentGatewayException("Unsupported payment gateway: " + gateway);
        }
        log.debug("Payment gateway strategy selected gateway={}", gateway);
        return strategy;
    }
}
