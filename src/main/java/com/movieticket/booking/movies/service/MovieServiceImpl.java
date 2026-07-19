package com.movieticket.booking.movies.service;

import com.movieticket.booking.catalog.dto.MovieSearchCriteria;
import com.movieticket.booking.catalog.dto.MovieShowtimeCriteria;
import com.movieticket.booking.catalog.dto.ShowSearchCriteria;
import com.movieticket.booking.catalog.util.CatalogDateRange;
import com.movieticket.booking.commonutil.util.CatalogCityValidator;
import com.movieticket.booking.movies.dao.MovieDao;
import com.movieticket.booking.movies.dto.MovieCreateRequest;
import com.movieticket.booking.movies.dto.MovieDetailResponse;
import com.movieticket.booking.movies.dto.MovieResponse;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.shows.dto.ShowResponse;
import com.movieticket.booking.shows.service.ShowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class MovieServiceImpl implements MovieService {

    private static final Logger log = LoggerFactory.getLogger(MovieServiceImpl.class);

    private final MovieDao movieDao;
    private final ShowService showService;

    public MovieServiceImpl(MovieDao movieDao, ShowService showService) {
        this.movieDao = movieDao;
        this.showService = showService;
    }

    @Override
    public MovieResponse createMovie(MovieCreateRequest request) {
        validateCreateRequest(request);

        Movie movie = new Movie();
        movie.setTitle(request.getTitle().trim());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setGenre(trimToNull(request.getGenre()));
        movie.setRating(trimToNull(request.getRating()));
        movie = movieDao.save(movie);
        log.debug("Movie created movieId={} title={}", movie.getId(), movie.getTitle());
        return toResponse(movie);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovieResponse> searchMovies(MovieSearchCriteria criteria) {
        String city = CatalogCityValidator.requireCity(criteria.city());
        boolean upcoming = Boolean.TRUE.equals(criteria.upcoming());
        LocalDateTime now = LocalDateTime.now();

        List<MovieResponse> results = movieDao.searchInCity(
                city,
                criteria.theaterId(),
                CatalogDateRange.startOfDay(criteria.date()),
                CatalogDateRange.endOfDay(criteria.date()),
                upcoming,
                now,
                trimToNull(criteria.genre()),
                trimToNull(criteria.title())
        ).stream().map(this::toResponse).toList();
        log.debug("Movie catalog search city={} date={} theaterId={} resultCount={}",
                city, criteria.date(), criteria.theaterId(), results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public MovieResponse getMovie(Long id) {
        Movie movie = movieDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id=" + id));
        return toResponse(movie);
    }

    @Override
    @Transactional(readOnly = true)
    public MovieDetailResponse getMovieWithShowtimes(Long id, MovieShowtimeCriteria criteria) {
        Movie movie = movieDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id=" + id));
        String city = CatalogCityValidator.requireCity(criteria.city());
        LocalDate resolvedDate = CatalogDateRange.resolveDate(criteria.date());

        List<ShowResponse> todayShows = showService.searchShows(
                showtimeCriteria(city, id, criteria, resolvedDate));
        List<ShowResponse> upcomingShows = showService.searchShowsFrom(
                showtimeCriteria(city, id, criteria, null),
                resolvedDate.plusDays(1));

        MovieDetailResponse response = toDetailResponse(movie);
        response.setTodayShows(todayShows);
        response.setUpcomingShows(upcomingShows);
        log.debug("Movie showtimes movieId={} city={} date={} todayCount={} upcomingCount={}",
                id, city, resolvedDate, todayShows.size(), upcomingShows.size());
        return response;
    }

    MovieResponse toResponse(Movie movie) {
        MovieResponse response = new MovieResponse();
        populateMovieFields(movie, response);
        return response;
    }

    private MovieDetailResponse toDetailResponse(Movie movie) {
        MovieDetailResponse response = new MovieDetailResponse();
        populateMovieFields(movie, response);
        return response;
    }

    private void populateMovieFields(Movie movie, MovieResponse response) {
        response.setId(movie.getId());
        response.setTitle(movie.getTitle());
        response.setDurationMinutes(movie.getDurationMinutes());
        response.setGenre(movie.getGenre());
        response.setRating(movie.getRating());
    }

    private ShowSearchCriteria showtimeCriteria(String city, Long movieId, MovieShowtimeCriteria criteria,
                                                LocalDate date) {
        return new ShowSearchCriteria(city, movieId, criteria.theaterId(), criteria.screenId(),
                date, null, null, null);
    }

    private void validateCreateRequest(MovieCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Movie request body is required");
        }
        if (!StringUtils.hasText(request.getTitle())) {
            throw new ValidationException("Movie title is required");
        }
        if (request.getDurationMinutes() == null || request.getDurationMinutes() < 1) {
            throw new ValidationException("durationMinutes must be at least 1");
        }
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
