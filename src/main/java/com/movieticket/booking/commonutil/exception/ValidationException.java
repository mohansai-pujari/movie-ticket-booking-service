package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class ValidationException extends BookingException {

    public ValidationException(String message) {
        super(ErrorCodes.VALIDATION_ERROR, message);
    }
}
