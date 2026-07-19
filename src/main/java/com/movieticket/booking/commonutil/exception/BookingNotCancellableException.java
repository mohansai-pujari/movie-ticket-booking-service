package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class BookingNotCancellableException extends BookingException {

    public BookingNotCancellableException(String message) {
        super(ErrorCodes.BOOKING_NOT_CANCELLABLE, message);
    }
}
