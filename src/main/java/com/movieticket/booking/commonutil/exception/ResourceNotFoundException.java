package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class ResourceNotFoundException extends BookingException {

    public ResourceNotFoundException(String message) {
        super(ErrorCodes.RESOURCE_NOT_FOUND, message);
    }
}
