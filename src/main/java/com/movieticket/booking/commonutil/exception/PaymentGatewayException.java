package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class PaymentGatewayException extends BookingException {

    public PaymentGatewayException(String message) {
        super(ErrorCodes.PAYMENT_GATEWAY_ERROR, message);
    }
}
