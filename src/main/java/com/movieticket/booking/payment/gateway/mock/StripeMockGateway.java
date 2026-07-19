package com.movieticket.booking.payment.gateway.mock;

import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.payment.gateway.AbstractMockPaymentGateway;
import com.movieticket.booking.payment.gateway.PaymentRequest;
import com.movieticket.booking.payment.gateway.PaymentResult;
import org.springframework.stereotype.Component;

@Component
public class StripeMockGateway extends AbstractMockPaymentGateway {

    @Override
    public PaymentGateway getGateway() {
        return PaymentGateway.STRIPE;
    }

    @Override
    protected PaymentResult doProcess(PaymentRequest request) {
        return success(PaymentGateway.STRIPE, "stripe_mock_" + request.bookingReference());
    }
}
