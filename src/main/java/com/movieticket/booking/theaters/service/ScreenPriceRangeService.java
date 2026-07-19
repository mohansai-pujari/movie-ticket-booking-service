package com.movieticket.booking.theaters.service;

import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.theaters.dto.PriceRangeDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ScreenPriceRangeService {

    private final SeatDao seatDao;

    public ScreenPriceRangeService(SeatDao seatDao) {
        this.seatDao = seatDao;
    }

    public PriceRangeDto computeForScreen(Long screenId) {
        List<Seat> seats = seatDao.findByScreen_IdOrderByRowLabelAscSeatNumberAsc(screenId);
        return computeFromSeats(seats);
    }

    public PriceRangeDto computeForTheater(Long theaterId) {
        List<Seat> seats = seatDao.findByTheater_Id(theaterId);
        return computeFromSeats(seats);
    }

    private PriceRangeDto computeFromSeats(List<Seat> seats) {
        if (seats.isEmpty()) {
            return null;
        }
        BigDecimal min = seats.stream()
                .map(Seat::getBasePrice)
                .min(Comparator.naturalOrder())
                .orElseThrow();
        BigDecimal max = seats.stream()
                .map(Seat::getBasePrice)
                .max(Comparator.naturalOrder())
                .orElseThrow();
        return new PriceRangeDto(min, max);
    }
}
