package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class UnauthorizedBookingAccessException extends BookingException {

    public UnauthorizedBookingAccessException(String message) {
        super(ErrorCodes.UNAUTHORIZED_BOOKING_ACCESS, message);
    }
}
