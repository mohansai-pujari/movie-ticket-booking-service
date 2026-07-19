package com.movieticket.booking.movies.dto;

import com.movieticket.booking.shows.dto.ShowResponse;

import java.util.List;

public class MovieWithShowsResponse extends MovieResponse {

    private List<ShowResponse> shows;

    public List<ShowResponse> getShows() {
        return shows;
    }

    public void setShows(List<ShowResponse> shows) {
        this.shows = shows;
    }
}
