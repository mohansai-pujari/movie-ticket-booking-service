package com.movieticket.booking.theaters.service;

import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.theaters.dto.ScreenResponse;
import com.movieticket.booking.theaters.entity.Screen;
import org.springframework.stereotype.Component;

@Component
public class ScreenResponseMapper {

    private final SeatDao seatDao;
    private final ScreenPriceRangeService screenPriceRangeService;

    public ScreenResponseMapper(SeatDao seatDao, ScreenPriceRangeService screenPriceRangeService) {
        this.seatDao = seatDao;
        this.screenPriceRangeService = screenPriceRangeService;
    }

    public ScreenResponse toResponse(Screen screen) {
        ScreenResponse response = new ScreenResponse();
        response.setId(screen.getId());
        response.setTheaterId(screen.getTheater().getId());
        response.setName(screen.getName());
        response.setScreenNumber(screen.getScreenNumber());
        response.setSeatCount((int) seatDao.countByScreen_Id(screen.getId()));
        response.setPriceRange(screenPriceRangeService.computeForScreen(screen.getId()));
        return response;
    }
}
