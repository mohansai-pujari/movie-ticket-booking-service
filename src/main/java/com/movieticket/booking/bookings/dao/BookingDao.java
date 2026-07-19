package com.movieticket.booking.bookings.dao;
import com.movieticket.booking.bookings.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingDao extends JpaRepository<Booking, Long> {

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    @Query("SELECT b FROM Booking b JOIN FETCH b.show JOIN FETCH b.seat WHERE b.idempotencyKey = :key")
    Optional<Booking> findDetailedByIdempotencyKey(@Param("key") String key);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.theater
            JOIN FETCH b.seat
            WHERE b.id = :id
            """)
    Optional<Booking> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.theater
            JOIN FETCH b.seat
            WHERE b.userReference = :userReference
              AND b.status = com.movieticket.booking.commonutil.enums.BookingStatus.CONFIRMED
              AND s.startTime > :now
            ORDER BY s.startTime ASC
            """)
    List<Booking> findUpcomingByUserReference(@Param("userReference") String userReference,
                                              @Param("now") LocalDateTime now);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.theater
            JOIN FETCH b.seat
            WHERE b.userReference = :userReference
              AND b.status = com.movieticket.booking.commonutil.enums.BookingStatus.CONFIRMED
              AND s.startTime <= :now
            ORDER BY s.startTime DESC
            """)
    List<Booking> findOngoingCandidatesByUserReference(@Param("userReference") String userReference,
                                                         @Param("now") LocalDateTime now);
}
