package com.movieticket.booking.bookings.dto;

import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.invoice.dto.InvoiceResponse;

import java.math.BigDecimal;

public class CancelBookingResponse {

    private Long bookingId;
    private BookingStatus status;
    private BigDecimal refundAmount;
    private InvoiceResponse refundInvoice;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }

    public InvoiceResponse getRefundInvoice() {
        return refundInvoice;
    }

    public void setRefundInvoice(InvoiceResponse refundInvoice) {
        this.refundInvoice = refundInvoice;
    }
}
