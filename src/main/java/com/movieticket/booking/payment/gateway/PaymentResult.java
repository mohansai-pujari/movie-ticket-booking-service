package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.PaymentStatus;

public record PaymentResult(
        PaymentGateway gateway,
        PaymentStatus status,
        String gatewayTxnId,
        String failureCode,
        String failureMessage
) {
}
