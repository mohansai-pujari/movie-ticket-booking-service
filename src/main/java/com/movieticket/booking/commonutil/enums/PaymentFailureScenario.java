package com.movieticket.booking.commonutil.enums;
public enum PaymentFailureScenario {
    NONE,
    DECLINED,
    TIMEOUT,
    INSUFFICIENT_FUNDS,
    GATEWAY_DOWN,
    INVALID_VPA,
    LIMIT_EXCEEDED,
    DUPLICATE
}
