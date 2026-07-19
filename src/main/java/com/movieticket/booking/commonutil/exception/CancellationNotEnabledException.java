package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class CancellationNotEnabledException extends BookingException {

    public CancellationNotEnabledException(String message) {
        super(ErrorCodes.CANCELLATION_NOT_ENABLED, message);
    }
}
