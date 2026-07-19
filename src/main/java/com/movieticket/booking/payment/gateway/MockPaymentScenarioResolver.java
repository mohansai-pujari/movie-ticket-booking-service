package com.movieticket.booking.payment.gateway;
import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import org.springframework.stereotype.Component;

@Component
public class MockPaymentScenarioResolver {

    private final BookingProperties bookingProperties;

    public MockPaymentScenarioResolver(BookingProperties bookingProperties) {
        this.bookingProperties = bookingProperties;
    }

    public PaymentResult resolve(PaymentRequest request) {
        if (!bookingProperties.isMockPaymentFailureEnabled()) {
            return null;
        }
        PaymentFailureScenario scenario = request.simulateFailure();
        if (scenario == null || scenario == PaymentFailureScenario.NONE) {
            return null;
        }
        return switch (scenario) {
            case DECLINED -> failure(request.gateway(), declineCode(request.gateway()), "Mock: payment declined");
            case TIMEOUT -> failure(request.gateway(), "GATEWAY_TIMEOUT", "Mock: gateway timeout");
            case INSUFFICIENT_FUNDS -> insufficientFunds(request.gateway());
            case GATEWAY_DOWN -> failure(request.gateway(), "GATEWAY_DOWN", "Mock: gateway unavailable");
            case INVALID_VPA -> failure(PaymentGateway.BHIM, "INVALID_VPA", "Mock: invalid UPI VPA");
            case LIMIT_EXCEEDED -> failure(PaymentGateway.PAYTM, "TXN_LIMIT_EXCEEDED", "Mock: wallet limit exceeded");
            case DUPLICATE -> failure(request.gateway(), "DUPLICATE_PAYMENT", "Mock: duplicate transaction");
            default -> null;
        };
    }

    private PaymentResult insufficientFunds(PaymentGateway gateway) {
        return switch (gateway) {
            case PAYTM -> failure(gateway, "LOW_BALANCE", "Mock: insufficient wallet balance");
            case BHIM -> failure(gateway, "INSUFFICIENT_BALANCE", "Mock: insufficient UPI balance");
            case STRIPE -> failure(gateway, "INSUFFICIENT_FUNDS", "Mock: insufficient card balance");
            default -> failure(gateway, "INSUFFICIENT_FUNDS", "Mock: insufficient funds");
        };
    }

    private String declineCode(PaymentGateway gateway) {
        return switch (gateway) {
            case RAZORPAY -> "CARD_DECLINED";
            case PAYTM -> "WALLET_DECLINED";
            case BHIM -> "UPI_DECLINED";
            case STRIPE -> "CARD_DECLINED";
        };
    }

    private PaymentResult failure(PaymentGateway gateway, String code, String message) {
        return new PaymentResult(gateway, PaymentStatus.FAILED, null, code, message);
    }
}
