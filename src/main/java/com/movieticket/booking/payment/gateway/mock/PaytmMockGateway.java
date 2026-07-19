package com.movieticket.booking.payment.gateway.mock;
import com.movieticket.booking.payment.gateway.AbstractMockPaymentGateway;
import com.movieticket.booking.payment.gateway.PaymentRequest;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import org.springframework.stereotype.Component;

@Component
public class PaytmMockGateway extends AbstractMockPaymentGateway {

    @Override
    public PaymentGateway getGateway() {
        return PaymentGateway.PAYTM;
    }

    @Override
    protected PaymentResult doProcess(PaymentRequest request) {
        return success(PaymentGateway.PAYTM, "paytm_mock_" + request.bookingReference());
    }
}
