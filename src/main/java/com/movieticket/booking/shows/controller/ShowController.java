package com.movieticket.booking.shows.controller;

import com.movieticket.booking.catalog.dto.ShowSearchCriteria;
import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.seats.dto.ShowSeatResponse;
import com.movieticket.booking.seats.service.ShowSeatService;
import com.movieticket.booking.shows.dto.ShowCreateRequest;
import com.movieticket.booking.shows.dto.ShowResponse;
import com.movieticket.booking.shows.service.ShowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_SHOWS)
@Tag(name = ApiTags.SHOWS, description = "Step 4 — Showtimes (create + browse by city)")
public class ShowController {

    private final ShowService showService;
    private final ShowSeatService showSeatService;

    public ShowController(ShowService showService, ShowSeatService showSeatService) {
        this.showService = showService;
        this.showSeatService = showSeatService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create showtime",
            description = """
                    Schedules a show for a movie on a theater screen. Requires existing movie, theater, and screen.
                    `price` is optional when the screen already has seats (defaults to minimum seat base price).
                    Screen must be free for `[startTime, startTime + movie duration + turnaround buffer]` — see `app.show.turnaround-buffer-minutes`.
                    """)
    public ShowResponse createShow(@RequestBody ShowCreateRequest request) {
        return showService.createShow(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update showtime",
            description = """
                    Updates movie, screen, start time, and/or price. Same validation as create, including screen
                    schedule conflict check (excluding this show). Returns `409 SCREEN_SCHEDULE_CONFLICT` when the
                    updated window overlaps another show on the same screen.
                    """)
    public ResponseEntity<ShowResponse> updateShow(
            @Parameter(description = "Show id") @PathVariable Long id,
            @RequestBody ShowCreateRequest request) {
        return ResponseEntity.ok(showService.updateShow(id, request));
    }

    @GetMapping
    @Operation(summary = "Search showtimes",
            description = """
                    Returns showtimes in the given **city** (required).
                    Combine with movieId, theaterId, screenId, date, genre, title, or upcoming as needed.
                    **date** defaults to today when omitted.
                    """)
    public ResponseEntity<List<ShowResponse>> searchShows(
            @Parameter(description = "City name (required)", required = true) @RequestParam String city,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) Long screenId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Boolean upcoming) {
        return ResponseEntity.ok(showService.searchShows(
                new ShowSearchCriteria(city, movieId, theaterId, screenId, date, upcoming, genre, title)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get showtime",
            description = "Returns show details including screenId and ticket price range.")
    public ResponseEntity<ShowResponse> getShow(@PathVariable Long id) {
        return ResponseEntity.ok(showService.getShow(id));
    }

    @GetMapping("/{id}/seats")
    @Operation(
            summary = "Get available seats and prices",
            description = """
                    Returns the full seat map for a show with:
                    - `status`: AVAILABLE, HELD, or BOOKED (per show — same physical seat can differ across showtimes)
                    - `basePrice`, `seatCategory`, and per-seat `pricing` preview (ticket + fees + GST)

                    Call this before POST /bookings to pick an AVAILABLE seat.
                    """)
    public ResponseEntity<List<ShowSeatResponse>> getShowSeats(@PathVariable Long id) {
        return ResponseEntity.ok(showSeatService.getSeatMap(id));
    }
}
