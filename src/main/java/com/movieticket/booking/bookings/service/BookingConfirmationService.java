package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.entity.Booking;

import java.util.List;

public interface BookingConfirmationService {

    void confirmBooking(Booking booking, Long showId, List<Long> seatIds);
}
