package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.dto.UserBookingsResponse;

public interface UserBookingQueryService {

    UserBookingsResponse listBookingsForUser(String userReference, String eventFilter);
}
