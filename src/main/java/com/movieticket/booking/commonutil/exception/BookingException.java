package com.movieticket.booking.commonutil.exception;
public abstract class BookingException extends RuntimeException {

    private final String errorCode;

    protected BookingException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
