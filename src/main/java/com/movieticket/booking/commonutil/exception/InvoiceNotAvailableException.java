package com.movieticket.booking.commonutil.exception;
import com.movieticket.booking.commonutil.constant.ErrorCodes;

public class InvoiceNotAvailableException extends BookingException {

    public InvoiceNotAvailableException(String message) {
        super(ErrorCodes.INVOICE_NOT_AVAILABLE, message);
    }
}
