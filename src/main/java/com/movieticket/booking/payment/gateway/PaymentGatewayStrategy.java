package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.commonutil.enums.PaymentGateway;

public interface PaymentGatewayStrategy {

    PaymentGateway getGateway();

    PaymentResult process(PaymentRequest request);
}
