package com.movieticket.booking.seats.service;
import com.movieticket.booking.seats.dto.ShowSeatResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.seats.entity.ShowSeat;

import java.util.List;

public interface ShowSeatService {

    List<ShowSeatResponse> getSeatMap(Long showId);

    ShowSeat lockSeat(Long showId, Long seatId);

    void ensureInitialized(Long showId);

    void assignBooking(Long showId, Long seatId, Booking booking);

    void extendHoldForPayment(Long showId, Long seatId);

    void releaseSeat(Long showId, Long seatId);

    void cancelBookedSeat(Long showId, Long seatId, Booking booking);

    void confirmSeat(Long showId, Long seatId, Booking booking);

    int releaseExpiredHolds();

    void lockSeats(Long showId, List<Long> seatIds);

    void assignBookingToSeats(Long showId, List<Long> seatIds, Booking booking);

    void extendHoldForPaymentSeats(Long showId, List<Long> seatIds);

    void releaseSeats(Long showId, List<Long> seatIds);

    void confirmSeats(Long showId, List<Long> seatIds, Booking booking);

    void cancelBookedSeats(Long showId, List<Long> seatIds, Booking booking);
}
