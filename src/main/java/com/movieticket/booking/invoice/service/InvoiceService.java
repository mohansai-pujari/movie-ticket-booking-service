package com.movieticket.booking.invoice.service;

import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.payment.entity.Payment;

import java.util.List;

public interface InvoiceService {

    InvoiceResponse generatePaymentInvoice(Booking booking, Payment payment);

    InvoiceResponse generateRefundInvoice(Booking booking, Payment payment, String refundGatewayTxnId);

    InvoiceResponse getInvoice(Long bookingId, InvoiceType type, String userReference);

    List<InvoiceResponse> listInvoicesForBooking(Long bookingId, String userReference);
}
