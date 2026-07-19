package com.movieticket.booking.shows.service;

import com.movieticket.booking.catalog.dto.ShowSearchCriteria;
import com.movieticket.booking.catalog.util.CatalogDateRange;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.commonutil.util.CatalogCityValidator;
import com.movieticket.booking.movies.dao.MovieDao;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.shows.dao.ShowDao;
import com.movieticket.booking.shows.dto.ShowCreateRequest;
import com.movieticket.booking.shows.dto.ShowResponse;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.shows.util.ShowScheduleEnricher;
import com.movieticket.booking.theaters.dao.ScreenDao;
import com.movieticket.booking.theaters.dao.TheaterDao;
import com.movieticket.booking.theaters.entity.Screen;
import com.movieticket.booking.theaters.entity.Theater;
import com.movieticket.booking.theaters.service.ScreenPriceRangeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class ShowServiceImpl implements ShowService {

    private static final Logger log = LoggerFactory.getLogger(ShowServiceImpl.class);

    private final ShowDao showDao;
    private final MovieDao movieDao;
    private final TheaterDao theaterDao;
    private final ScreenDao screenDao;
    private final SeatDao seatDao;
    private final ScreenPriceRangeService screenPriceRangeService;
    private final ShowScheduleValidator showScheduleValidator;

    public ShowServiceImpl(ShowDao showDao, MovieDao movieDao, TheaterDao theaterDao, ScreenDao screenDao,
                           SeatDao seatDao, ScreenPriceRangeService screenPriceRangeService,
                           ShowScheduleValidator showScheduleValidator) {
        this.showDao = showDao;
        this.movieDao = movieDao;
        this.theaterDao = theaterDao;
        this.screenDao = screenDao;
        this.seatDao = seatDao;
        this.screenPriceRangeService = screenPriceRangeService;
        this.showScheduleValidator = showScheduleValidator;
    }

    @Override
    public ShowResponse createShow(ShowCreateRequest request) {
        validateCreateRequest(request);

        Movie movie = movieDao.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id=" + request.getMovieId()));
        Theater theater = theaterDao.findById(request.getTheaterId())
                .orElseThrow(() -> new ResourceNotFoundException("Theater not found with id=" + request.getTheaterId()));
        Screen screen = screenDao.findByIdAndTheater_Id(request.getScreenId(), request.getTheaterId())
                .orElseThrow(() -> new ValidationException(
                        "Screen id=" + request.getScreenId() + " does not belong to theater id=" + request.getTheaterId()));

        Show show = new Show();
        show.setMovie(movie);
        show.setTheater(theater);
        show.setScreen(screen);
        show.setStartTime(request.getStartTime());
        show.setPrice(resolveReferencePrice(request.getPrice(), screen.getId()));
        showScheduleValidator.assertScreenAvailable(screen.getId(), movie, show.getStartTime(), null);
        show = showDao.save(show);
        log.debug("Show created showId={} movieId={} theaterId={} screenId={} startTime={}",
                show.getId(), movie.getId(), theater.getId(), screen.getId(), show.getStartTime());
        return toResponse(show);
    }

    @Override
    public ShowResponse updateShow(Long id, ShowCreateRequest request) {
        validateCreateRequest(request);

        Show show = showDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id=" + id));

        Movie movie = movieDao.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id=" + request.getMovieId()));
        Theater theater = theaterDao.findById(request.getTheaterId())
                .orElseThrow(() -> new ResourceNotFoundException("Theater not found with id=" + request.getTheaterId()));
        Screen screen = screenDao.findByIdAndTheater_Id(request.getScreenId(), request.getTheaterId())
                .orElseThrow(() -> new ValidationException(
                        "Screen id=" + request.getScreenId() + " does not belong to theater id=" + request.getTheaterId()));

        showScheduleValidator.assertScreenAvailable(screen.getId(), movie, request.getStartTime(), show.getId());

        show.setMovie(movie);
        show.setTheater(theater);
        show.setScreen(screen);
        show.setStartTime(request.getStartTime());
        show.setPrice(resolveReferencePrice(request.getPrice(), screen.getId()));
        show = showDao.save(show);
        log.debug("Show updated showId={} movieId={} theaterId={} screenId={} startTime={}",
                show.getId(), movie.getId(), theater.getId(), screen.getId(), show.getStartTime());
        return toResponse(show);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShowResponse> searchShows(ShowSearchCriteria criteria) {
        List<ShowResponse> results = executeSearch(
                criteria,
                CatalogDateRange.startOfDay(criteria.date()),
                CatalogDateRange.endOfDay(criteria.date()),
                Boolean.TRUE.equals(criteria.upcoming()));
        log.debug("Show search city={} date={} movieId={} theaterId={} resultCount={}",
                criteria.city(), criteria.date(), criteria.movieId(), criteria.theaterId(), results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShowResponse> searchShowsFrom(ShowSearchCriteria criteria, LocalDate fromDate) {
        List<ShowResponse> results = executeSearch(
                criteria,
                CatalogDateRange.startOfDay(fromDate),
                null,
                false);
        log.debug("Show search from date city={} fromDate={} movieId={} theaterId={} resultCount={}",
                criteria.city(), fromDate, criteria.movieId(), criteria.theaterId(), results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public ShowResponse getShow(Long id) {
        Show show = showDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id=" + id));
        return toResponse(show);
    }

    private void validateCreateRequest(ShowCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Show request body is required");
        }
        if (request.getMovieId() == null) {
            throw new ValidationException("movieId is required");
        }
        if (request.getTheaterId() == null) {
            throw new ValidationException("theaterId is required");
        }
        if (request.getScreenId() == null) {
            throw new ValidationException("screenId is required");
        }
        if (request.getStartTime() == null) {
            throw new ValidationException("startTime is required");
        }
        if (!request.getStartTime().isAfter(LocalDateTime.now())) {
            throw new ValidationException("startTime must be in the future");
        }
        if (request.getPrice() != null && request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("price must be greater than zero when provided");
        }
    }

    private BigDecimal resolveReferencePrice(BigDecimal requestedPrice, Long screenId) {
        if (requestedPrice != null) {
            return requestedPrice;
        }
        return seatDao.findByScreen_IdOrderByRowLabelAscSeatNumberAsc(screenId).stream()
                .map(seat -> seat.getBasePrice())
                .min(Comparator.naturalOrder())
                .orElseThrow(() -> new ValidationException(
                        "price is required when screen has no seats; create seats first or provide price"));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private List<ShowResponse> executeSearch(ShowSearchCriteria criteria, LocalDateTime dateStart,
                                             LocalDateTime dateEnd, boolean upcoming) {
        String city = CatalogCityValidator.requireCity(criteria.city());
        return showDao.search(
                city,
                criteria.movieId(),
                criteria.theaterId(),
                criteria.screenId(),
                dateStart,
                dateEnd,
                upcoming,
                LocalDateTime.now(),
                trimToNull(criteria.genre()),
                trimToNull(criteria.title())
        ).stream().map(this::toResponse).toList();
    }

    ShowResponse toResponse(Show show) {
        ShowResponse response = new ShowResponse();
        response.setId(show.getId());
        response.setMovieId(show.getMovie().getId());
        response.setTheaterId(show.getTheater().getId());
        response.setScreenId(show.getScreen().getId());
        response.setStartTime(show.getStartTime());
        response.setPrice(show.getPrice());
        response.setPriceRange(screenPriceRangeService.computeForScreen(show.getScreen().getId()));
        ShowScheduleEnricher.enrich(response, show.getStartTime());
        return response;
    }
}
