package com.movieticket.booking.commonutil.constant;
public final class HeaderConstants {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String CORRELATION_ID = "X-Correlation-Id";
    public static final String MOCK_PAYMENT_SCENARIO = "X-Mock-Payment-Scenario";

    private HeaderConstants() {
    }
}
