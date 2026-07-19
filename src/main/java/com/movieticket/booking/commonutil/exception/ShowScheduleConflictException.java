package com.movieticket.booking.commonutil.exception;

import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class ShowScheduleConflictException extends BookingException {

    public ShowScheduleConflictException(String message) {
        super(ErrorCodes.SCREEN_SCHEDULE_CONFLICT, message);
    }
}
