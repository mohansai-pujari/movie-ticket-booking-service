package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class SeatUnavailableException extends BookingException {

    public SeatUnavailableException(String message) {
        super(ErrorCodes.SEAT_UNAVAILABLE, message);
    }
}
