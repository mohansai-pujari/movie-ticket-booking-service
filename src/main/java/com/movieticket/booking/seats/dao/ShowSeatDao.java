package com.movieticket.booking.seats.dao;
import com.movieticket.booking.seats.entity.ShowSeat;
import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShowSeatDao extends JpaRepository<ShowSeat, Long> {

    List<ShowSeat> findByShow_Id(Long showId);

    Optional<ShowSeat> findByShow_IdAndSeat_Id(Long showId, Long seatId);

    List<ShowSeat> findByStatusAndHoldExpiresAtBefore(ShowSeatStatus status, LocalDateTime expiry);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ss FROM ShowSeat ss WHERE ss.show.id = :showId AND ss.seat.id = :seatId")
    Optional<ShowSeat> findByShowIdAndSeatIdForUpdate(@Param("showId") Long showId, @Param("seatId") Long seatId);
}
