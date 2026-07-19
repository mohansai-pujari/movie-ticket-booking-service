package com.movieticket.booking.movies.controller;

import com.movieticket.booking.catalog.dto.MovieSearchCriteria;
import com.movieticket.booking.catalog.dto.MovieShowtimeCriteria;
import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.movies.dto.MovieCreateRequest;
import com.movieticket.booking.movies.dto.MovieDetailResponse;
import com.movieticket.booking.movies.dto.MovieResponse;
import com.movieticket.booking.movies.service.MovieService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_MOVIES)
@Tag(name = ApiTags.MOVIES, description = "Step 1 — Movie catalog (create + browse by city)")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create movie", description = "Adds a movie to the catalog. Returns auto-generated movie id.")
    public MovieResponse createMovie(@RequestBody MovieCreateRequest request) {
        return movieService.createMovie(request);
    }

    @GetMapping
    @Operation(summary = "List movies in city",
            description = """
                    Returns movies that have showtimes in the given **city** (required).
                    Without city the catalog would be unbounded — city is mandatory.
                    **date** defaults to today when omitted.
                    """)
    public ResponseEntity<List<MovieResponse>> listMovies(
            @Parameter(description = "City name (required)", required = true) @RequestParam String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Boolean upcoming) {
        return ResponseEntity.ok(movieService.searchMovies(
                new MovieSearchCriteria(city, date, genre, title, theaterId, upcoming)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get movie",
            description = """
                    Returns movie details by id.
                    When **city** is provided, also returns **todayShows** (for **date**, default today)
                    and **upcomingShows** (from the next calendar day onward).
                    Optional **screenId** / **theaterId** narrow showtimes to one screen or theater.
                    """)
    public ResponseEntity<?> getMovie(
            @PathVariable Long id,
            @Parameter(description = "City name — when set, includes today and upcoming showtimes")
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) Long screenId) {
        if (StringUtils.hasText(city)) {
            return ResponseEntity.ok(movieService.getMovieWithShowtimes(id,
                    new MovieShowtimeCriteria(city.trim(), date, theaterId, screenId)));
        }
        return ResponseEntity.ok(movieService.getMovie(id));
    }
}
