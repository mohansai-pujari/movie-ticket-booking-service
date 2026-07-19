package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.bookings.dto.UserBookingsResponse;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.payment.dto.PaymentResponse;

import java.util.List;

public interface BookingService {

    BookingResponse createBooking(BookingRequest request, String idempotencyKey);

    BookingResponse getBooking(Long id);

    PaymentResponse getPayment(Long bookingId, PaymentType type);

    CancelBookingResponse cancelBooking(Long bookingId, String userReference);

    InvoiceResponse getInvoice(Long bookingId, InvoiceType type, String userReference);

    List<InvoiceResponse> listInvoices(Long bookingId, String userReference);

    UserBookingsResponse listUserBookings(String userReference, String eventFilter);
}
