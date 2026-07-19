package com.movieticket.booking.shows.service;

import com.movieticket.booking.catalog.dto.ShowSearchCriteria;
import com.movieticket.booking.shows.dto.ShowCreateRequest;
import com.movieticket.booking.shows.dto.ShowResponse;

import java.time.LocalDate;
import java.util.List;

public interface ShowService {

    ShowResponse createShow(ShowCreateRequest request);

    ShowResponse updateShow(Long id, ShowCreateRequest request);

    List<ShowResponse> searchShows(ShowSearchCriteria criteria);

    List<ShowResponse> searchShowsFrom(ShowSearchCriteria criteria, LocalDate fromDate);

    ShowResponse getShow(Long id);
}
