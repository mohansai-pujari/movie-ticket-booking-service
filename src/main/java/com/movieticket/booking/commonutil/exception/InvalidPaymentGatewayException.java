package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class InvalidPaymentGatewayException extends BookingException {

    public InvalidPaymentGatewayException(String message) {
        super(ErrorCodes.INVALID_PAYMENT_GATEWAY, message);
    }
}
