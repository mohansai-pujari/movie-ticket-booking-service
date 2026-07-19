package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class PaymentFailedException extends BookingException {

    public PaymentFailedException(String message) {
        super(ErrorCodes.PAYMENT_FAILED, message);
    }
}
