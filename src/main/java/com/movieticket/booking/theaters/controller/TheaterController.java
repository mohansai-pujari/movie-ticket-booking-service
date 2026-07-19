package com.movieticket.booking.theaters.controller;

import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.seats.dto.BulkSeatCreateRequest;
import com.movieticket.booking.seats.dto.BulkSeatCreateResponse;
import com.movieticket.booking.seats.service.SeatBulkService;
import com.movieticket.booking.theaters.dto.TheaterCreateRequest;
import com.movieticket.booking.theaters.dto.TheaterResponse;
import com.movieticket.booking.theaters.service.TheaterService;
import com.movieticket.booking.movies.dto.MovieWithShowsResponse;
import com.movieticket.booking.theaters.dto.TheaterScheduleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_THEATERS)
@Tag(name = ApiTags.THEATERS, description = "Step 3 — Theaters, screens, bulk seat setup (create + browse)")
public class TheaterController {

    private final TheaterService theaterService;
    private final SeatBulkService seatBulkService;

    public TheaterController(TheaterService theaterService, SeatBulkService seatBulkService) {
        this.theaterService = theaterService;
        this.seatBulkService = seatBulkService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create theater",
            description = "Creates a theater with auto-provisioned screens. **city** is required in the request body.")
    public TheaterResponse createTheater(@RequestBody TheaterCreateRequest request) {
        return theaterService.createTheater(request);
    }

    @GetMapping
    @Operation(summary = "List theaters in city",
            description = "Returns theaters in the given **city** (required). Optionally filter by movieId, date, or name. **date** defaults to today when omitted.")
    public List<TheaterResponse> listTheaters(
            @Parameter(description = "City name (required)", required = true) @RequestParam String city,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String name) {
        return theaterService.listTheaters(city, movieId, date, name);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get theater",
            description = """
                    Returns theater details including:
                    - `cancellation`: AVAILABLE or NOT_AVAILABLE (derived from cancellationEnabled)
                    - screens, seat counts, and price ranges
                    """)
    public TheaterResponse getTheater(@Parameter(description = "Theater id") @PathVariable Long id) {
        return theaterService.getTheater(id);
    }

    @GetMapping("/{id}/movies")
    @Operation(summary = "Movies at theater",
            description = "Returns distinct movies with showtimes at this theater. **city** must match the theater's city. **date** defaults to today when omitted.")
    public List<MovieWithShowsResponse> listMoviesAtTheater(
            @PathVariable Long id,
            @RequestParam String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return theaterService.listMoviesAtTheater(id, city, date);
    }

    @GetMapping("/{id}/schedule")
    @Operation(summary = "Theater schedule by date",
            description = "Returns screens with showtimes grouped for the given **city**. **date** defaults to today when omitted.")
    public TheaterScheduleResponse getSchedule(
            @PathVariable Long id,
            @RequestParam String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return theaterService.getSchedule(id, city, date);
    }

    @PostMapping("/{theaterId}/screens/{screenId}/seats/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Bulk create seats",
            description = "Creates seats for a screen with row specs (e.g. A1-A12) and per-seat base prices.")
    public BulkSeatCreateResponse bulkCreateSeats(@PathVariable Long theaterId,
                                                  @PathVariable Long screenId,
                                                  @RequestBody BulkSeatCreateRequest request) {
        return seatBulkService.createSeatsBulk(theaterId, screenId, request);
    }
}
