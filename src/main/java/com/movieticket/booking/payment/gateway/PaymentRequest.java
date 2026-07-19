package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;

import java.math.BigDecimal;

public record PaymentRequest(
        PaymentGateway gateway,
        BigDecimal amount,
        String bookingReference,
        PaymentFailureScenario simulateFailure
) {
}
