package com.movieticket.booking.movies.service;

import com.movieticket.booking.catalog.dto.MovieSearchCriteria;
import com.movieticket.booking.catalog.dto.MovieShowtimeCriteria;
import com.movieticket.booking.movies.dto.MovieCreateRequest;
import com.movieticket.booking.movies.dto.MovieDetailResponse;
import com.movieticket.booking.movies.dto.MovieResponse;

import java.util.List;

public interface MovieService {

    MovieResponse createMovie(MovieCreateRequest request);

    List<MovieResponse> searchMovies(MovieSearchCriteria criteria);

    MovieResponse getMovie(Long id);

    MovieDetailResponse getMovieWithShowtimes(Long id, MovieShowtimeCriteria criteria);
}
