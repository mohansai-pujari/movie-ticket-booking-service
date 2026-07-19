package com.movieticket.booking.commonutil.constant;

public final class BookingWorkflowStepNames {

    public static final String VALIDATE_BOOKING = "VALIDATE_BOOKING";
    public static final String LOCK_SEAT_AND_CREATE_BOOKING = "LOCK_SEAT_AND_CREATE_BOOKING";
    public static final String PROCESS_PAYMENT = "PROCESS_PAYMENT";
    public static final String CONFIRM_BOOKING = "CONFIRM_BOOKING";
    public static final String GENERATE_INVOICE = "GENERATE_INVOICE";

    private BookingWorkflowStepNames() {
    }
}
