package com.movieticket.booking.bookings.dao;
import com.movieticket.booking.bookings.entity.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookingSeatDao extends JpaRepository<BookingSeat, Long> {

    List<BookingSeat> findByBooking_Id(Long bookingId);

    @Query("""
            SELECT bs FROM BookingSeat bs
            JOIN FETCH bs.seat
            WHERE bs.booking.id = :bookingId
            ORDER BY bs.seat.rowLabel ASC, bs.seat.seatNumber ASC
            """)
    List<BookingSeat> findByBookingIdWithSeat(@Param("bookingId") Long bookingId);

    @Query("""
            SELECT bs FROM BookingSeat bs
            JOIN FETCH bs.seat
            JOIN FETCH bs.booking
            WHERE bs.booking.id IN :bookingIds
            ORDER BY bs.booking.id ASC, bs.seat.rowLabel ASC, bs.seat.seatNumber ASC
            """)
    List<BookingSeat> findByBookingIdInWithSeat(@Param("bookingIds") List<Long> bookingIds);
}
