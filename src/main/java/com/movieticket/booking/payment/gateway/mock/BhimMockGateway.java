package com.movieticket.booking.payment.gateway.mock;
import com.movieticket.booking.payment.gateway.AbstractMockPaymentGateway;
import com.movieticket.booking.payment.gateway.PaymentRequest;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import org.springframework.stereotype.Component;

@Component
public class BhimMockGateway extends AbstractMockPaymentGateway {

    @Override
    public PaymentGateway getGateway() {
        return PaymentGateway.BHIM;
    }

    @Override
    protected PaymentResult doProcess(PaymentRequest request) {
        return success(PaymentGateway.BHIM, "bhim_mock_" + request.bookingReference());
    }
}
