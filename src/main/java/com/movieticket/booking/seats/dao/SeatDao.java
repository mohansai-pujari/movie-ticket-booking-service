package com.movieticket.booking.seats.dao;

import com.movieticket.booking.seats.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeatDao extends JpaRepository<Seat, Long> {

    List<Seat> findByTheater_Id(Long theaterId);

    List<Seat> findByScreen_IdOrderByRowLabelAscSeatNumberAsc(Long screenId);

    long countByScreen_Id(Long screenId);
}
