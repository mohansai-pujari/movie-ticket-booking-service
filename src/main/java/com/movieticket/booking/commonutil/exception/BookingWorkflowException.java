package com.movieticket.booking.commonutil.exception;

import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class BookingWorkflowException extends BookingException {

    public BookingWorkflowException(String message) {
        super(ErrorCodes.BOOKING_WORKFLOW_ERROR, message);
    }

    public BookingWorkflowException(String message, Throwable cause) {
        super(ErrorCodes.BOOKING_WORKFLOW_ERROR, message);
        initCause(cause);
    }
}
