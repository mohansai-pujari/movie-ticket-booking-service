package com.movieticket.booking.commonutil.constant;
public final class ErrorCodes {

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String SEAT_UNAVAILABLE = "SEAT_UNAVAILABLE";
    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String PAYMENT_GATEWAY_ERROR = "PAYMENT_GATEWAY_ERROR";
    public static final String SHOW_ALREADY_STARTED = "SHOW_ALREADY_STARTED";
    public static final String SCREEN_SCHEDULE_CONFLICT = "SCREEN_SCHEDULE_CONFLICT";
    public static final String INVALID_SEAT_FOR_SHOW = "INVALID_SEAT_FOR_SHOW";
    public static final String INVALID_PAYMENT_GATEWAY = "INVALID_PAYMENT_GATEWAY";
    public static final String INVALID_DISCOUNT_CODE = "INVALID_DISCOUNT_CODE";
    public static final String CANCELLATION_NOT_ENABLED = "CANCELLATION_NOT_ENABLED";
    public static final String CANCELLATION_WINDOW_CLOSED = "CANCELLATION_WINDOW_CLOSED";
    public static final String BOOKING_NOT_CANCELLABLE = "BOOKING_NOT_CANCELLABLE";
    public static final String UNAUTHORIZED_BOOKING_ACCESS = "UNAUTHORIZED_BOOKING_ACCESS";
    public static final String INVOICE_NOT_AVAILABLE = "INVOICE_NOT_AVAILABLE";
    public static final String BOOKING_WORKFLOW_ERROR = "BOOKING_WORKFLOW_ERROR";
    public static final String DUPLICATE_REQUEST = "DUPLICATE_REQUEST";
    public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private ErrorCodes() {
    }
}
