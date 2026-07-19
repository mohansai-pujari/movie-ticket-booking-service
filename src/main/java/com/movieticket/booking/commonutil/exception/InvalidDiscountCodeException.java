package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class InvalidDiscountCodeException extends BookingException {

    public InvalidDiscountCodeException(String message) {
        super(ErrorCodes.INVALID_DISCOUNT_CODE, message);
    }
}
