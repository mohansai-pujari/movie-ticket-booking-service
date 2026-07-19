package com.movieticket.booking.theaters.service;

import com.movieticket.booking.movies.dto.MovieWithShowsResponse;
import com.movieticket.booking.theaters.dto.TheaterCreateRequest;
import com.movieticket.booking.theaters.dto.TheaterResponse;
import com.movieticket.booking.theaters.dto.TheaterScheduleResponse;

import java.time.LocalDate;
import java.util.List;

public interface TheaterService {

    TheaterResponse createTheater(TheaterCreateRequest request);

    List<TheaterResponse> listTheaters(String city, Long movieId, LocalDate date, String name);

    TheaterResponse getTheater(Long id);

    List<MovieWithShowsResponse> listMoviesAtTheater(Long theaterId, String city, LocalDate date);

    TheaterScheduleResponse getSchedule(Long theaterId, String city, LocalDate date);
}
