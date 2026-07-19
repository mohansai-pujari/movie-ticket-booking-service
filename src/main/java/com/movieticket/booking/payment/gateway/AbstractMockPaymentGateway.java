package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import com.movieticket.booking.commonutil.exception.ValidationException;

public abstract class AbstractMockPaymentGateway implements PaymentGatewayStrategy {

    @Override
    public final PaymentResult process(PaymentRequest request) {
        validate(request);
        simulateNetworkLatency();
        return doProcess(request);
    }

    protected abstract PaymentResult doProcess(PaymentRequest request);

    protected void validate(PaymentRequest request) {
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ValidationException("Payment amount must be greater than zero");
        }
    }

    protected void simulateNetworkLatency() {
        // Subclasses override with gateway-specific delay
    }

    protected PaymentResult success(PaymentGateway gateway, String txnId) {
        return new PaymentResult(gateway, PaymentStatus.SUCCESS, txnId, null, null);
    }

    protected PaymentResult failure(PaymentGateway gateway, String code, String message) {
        return new PaymentResult(gateway, PaymentStatus.FAILED, null, code, message);
    }
}
