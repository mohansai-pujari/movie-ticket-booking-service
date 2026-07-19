package com.movieticket.booking.payment.gateway;

import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MockPaymentScenarioResolverTest {

    private MockPaymentScenarioResolver resolver;

    @BeforeEach
    void setUp() {
        BookingProperties properties = new BookingProperties();
        properties.setMockPaymentFailureEnabled(true);
        resolver = new MockPaymentScenarioResolver(properties);
    }

    @Test
    @DisplayName("Returns null when mock failures are disabled")
    void returnsNullWhenMockFailuresDisabled() {
        BookingProperties properties = new BookingProperties();
        properties.setMockPaymentFailureEnabled(false);
        MockPaymentScenarioResolver disabledResolver = new MockPaymentScenarioResolver(properties);

        PaymentRequest request = new PaymentRequest(
                PaymentGateway.PAYTM, BigDecimal.TEN, "ref-1", PaymentFailureScenario.DECLINED);

        assertThat(disabledResolver.resolve(request)).isNull();
    }

    @Test
    @DisplayName("Returns null for NONE failure scenario")
    void returnsNullForNoneScenario() {
        PaymentRequest request = new PaymentRequest(
                PaymentGateway.PAYTM, BigDecimal.TEN, "ref-1", PaymentFailureScenario.NONE);

        assertThat(resolver.resolve(request)).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = PaymentFailureScenario.class, names = {"DECLINED", "TIMEOUT", "GATEWAY_DOWN", "DUPLICATE"})
    @DisplayName("Returns FAILED result for generic failure scenarios")
    void returnsFailedResultForGenericScenarios(PaymentFailureScenario scenario) {
        PaymentRequest request = new PaymentRequest(
                PaymentGateway.RAZORPAY, BigDecimal.TEN, "ref-1", scenario);

        PaymentResult result = resolver.resolve(request);

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(result.gateway()).isEqualTo(PaymentGateway.RAZORPAY);
        assertThat(result.failureCode()).isNotBlank();
        assertThat(result.failureMessage()).isNotBlank();
    }

    @Test
    @DisplayName("INSUFFICIENT_FUNDS uses Paytm-specific failure code")
    void insufficientFundsPaytmCode() {
        PaymentRequest request = new PaymentRequest(
                PaymentGateway.PAYTM, BigDecimal.TEN, "ref-1", PaymentFailureScenario.INSUFFICIENT_FUNDS);

        PaymentResult result = resolver.resolve(request);

        assertThat(result.failureCode()).isEqualTo("LOW_BALANCE");
    }

    @Test
    @DisplayName("INVALID_VPA always uses BHIM gateway in failure result")
    void invalidVpaUsesBhimGateway() {
        PaymentRequest request = new PaymentRequest(
                PaymentGateway.RAZORPAY, BigDecimal.TEN, "ref-1", PaymentFailureScenario.INVALID_VPA);

        PaymentResult result = resolver.resolve(request);

        assertThat(result.gateway()).isEqualTo(PaymentGateway.BHIM);
        assertThat(result.failureCode()).isEqualTo("INVALID_VPA");
    }

    @Test
    @DisplayName("LIMIT_EXCEEDED always uses Paytm gateway in failure result")
    void limitExceededUsesPaytmGateway() {
        PaymentRequest request = new PaymentRequest(
                PaymentGateway.RAZORPAY, BigDecimal.TEN, "ref-1", PaymentFailureScenario.LIMIT_EXCEEDED);

        PaymentResult result = resolver.resolve(request);

        assertThat(result.gateway()).isEqualTo(PaymentGateway.PAYTM);
        assertThat(result.failureCode()).isEqualTo("TXN_LIMIT_EXCEEDED");
    }
}
