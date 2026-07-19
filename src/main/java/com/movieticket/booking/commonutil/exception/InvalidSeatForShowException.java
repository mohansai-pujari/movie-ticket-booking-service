package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class InvalidSeatForShowException extends BookingException {

    public InvalidSeatForShowException(String message) {
        super(ErrorCodes.INVALID_SEAT_FOR_SHOW, message);
    }
}
