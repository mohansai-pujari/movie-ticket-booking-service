package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class CancellationWindowClosedException extends BookingException {

    public CancellationWindowClosedException(String message) {
        super(ErrorCodes.CANCELLATION_WINDOW_CLOSED, message);
    }
}
