package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;

import java.util.Optional;

public interface IdempotentBookingLookup {

    Optional<BookingResponse> findExisting(BookingRequest request, String idempotencyKey);
}
