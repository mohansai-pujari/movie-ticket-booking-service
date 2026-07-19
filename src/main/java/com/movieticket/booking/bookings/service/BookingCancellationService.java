package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;

public interface BookingCancellationService {

    CancelBookingResponse cancelBooking(Long bookingId, String userReference);
}
