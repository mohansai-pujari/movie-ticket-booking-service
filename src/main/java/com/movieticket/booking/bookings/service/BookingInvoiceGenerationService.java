package com.movieticket.booking.bookings.service;

public interface BookingInvoiceGenerationService {

    void generatePaymentInvoiceForBooking(Long bookingId);
}
