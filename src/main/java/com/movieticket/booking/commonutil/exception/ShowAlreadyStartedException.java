package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class ShowAlreadyStartedException extends BookingException {

    public ShowAlreadyStartedException(String message) {
        super(ErrorCodes.SHOW_ALREADY_STARTED, message);
    }
}
