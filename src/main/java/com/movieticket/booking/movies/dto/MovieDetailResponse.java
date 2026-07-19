package com.movieticket.booking.movies.dto;

import com.movieticket.booking.shows.dto.ShowResponse;

import java.util.ArrayList;
import java.util.List;

public class MovieDetailResponse extends MovieResponse {

    private List<ShowResponse> todayShows = new ArrayList<>();
    private List<ShowResponse> upcomingShows = new ArrayList<>();

    public List<ShowResponse> getTodayShows() {
        return todayShows;
    }

    public void setTodayShows(List<ShowResponse> todayShows) {
        this.todayShows = todayShows;
    }

    public List<ShowResponse> getUpcomingShows() {
        return upcomingShows;
    }

    public void setUpcomingShows(List<ShowResponse> upcomingShows) {
        this.upcomingShows = upcomingShows;
    }
}
