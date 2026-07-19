package com.movieticket.booking.theaters.service;

import com.movieticket.booking.catalog.dto.ShowSearchCriteria;
import com.movieticket.booking.catalog.util.CatalogDateRange;
import com.movieticket.booking.commonutil.enums.CancellationAvailability;
import com.movieticket.booking.commonutil.enums.TheaterType;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.commonutil.util.CatalogCityValidator;
import com.movieticket.booking.movies.dao.MovieDao;
import com.movieticket.booking.movies.dto.MovieWithShowsResponse;
import com.movieticket.booking.shows.dto.ShowResponse;
import com.movieticket.booking.shows.service.ShowService;
import com.movieticket.booking.theaters.dao.ScreenDao;
import com.movieticket.booking.theaters.dao.TheaterDao;
import com.movieticket.booking.theaters.dto.TheaterCreateRequest;
import com.movieticket.booking.theaters.dto.TheaterResponse;
import com.movieticket.booking.theaters.dto.TheaterScheduleResponse;
import com.movieticket.booking.theaters.entity.Screen;
import com.movieticket.booking.theaters.entity.Theater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class TheaterServiceImpl implements TheaterService {

    private static final Logger log = LoggerFactory.getLogger(TheaterServiceImpl.class);

    private final TheaterDao theaterDao;
    private final ScreenDao screenDao;
    private final ScreenPriceRangeService screenPriceRangeService;
    private final ScreenResponseMapper screenResponseMapper;
    private final ShowService showService;
    private final MovieDao movieDao;

    public TheaterServiceImpl(TheaterDao theaterDao, ScreenDao screenDao,
                              ScreenPriceRangeService screenPriceRangeService, ShowService showService,
                              MovieDao movieDao, ScreenResponseMapper screenResponseMapper) {
        this.theaterDao = theaterDao;
        this.screenDao = screenDao;
        this.screenPriceRangeService = screenPriceRangeService;
        this.showService = showService;
        this.movieDao = movieDao;
        this.screenResponseMapper = screenResponseMapper;
    }

    @Override
    public TheaterResponse createTheater(TheaterCreateRequest request) {
        validateCreateRequest(request);

        TheaterType type = request.getTheaterType();
        int screenCount = resolveScreenCount(type, request.getScreenCount());

        Theater theater = new Theater();
        theater.setName(request.getName().trim());
        theater.setAddress(request.getAddress().trim());
        theater.setCity(request.getCity().trim());
        theater.setTheaterType(type);
        theater.setScreenCount(screenCount);
        theater.setDynamicPricingEnabled(Boolean.TRUE.equals(request.getDynamicPricingEnabled()));
        theater.setCancellationEnabled(Boolean.TRUE.equals(request.getCancellationEnabled()));
        theater = theaterDao.save(theater);

        List<Screen> screens = new ArrayList<>();
        for (int i = 1; i <= screenCount; i++) {
            Screen screen = new Screen();
            screen.setTheater(theater);
            screen.setScreenNumber(i);
            screen.setName("Screen " + i);
            screens.add(screenDao.save(screen));
        }

        log.debug("Theater created theaterId={} city={} screenCount={}", theater.getId(), theater.getCity(), screenCount);
        return toTheaterResponse(theater, screens);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheaterResponse> listTheaters(String city, Long movieId, LocalDate date, String name) {
        String normalizedCity = CatalogCityValidator.requireCity(city);
        List<TheaterResponse> results = theaterDao.searchInCity(
                normalizedCity,
                movieId,
                CatalogDateRange.startOfDay(date),
                CatalogDateRange.endOfDay(date),
                trimToNull(name)
        ).stream().map(theater -> toTheaterResponse(theater, List.of())).toList();
        log.debug("Theater catalog search city={} date={} movieId={} resultCount={}",
                normalizedCity, date, movieId, results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public TheaterResponse getTheater(Long id) {
        Theater theater = theaterDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Theater not found with id=" + id));
        List<Screen> screens = screenDao.findByTheater_IdOrderByScreenNumberAsc(id);
        return toTheaterResponse(theater, screens);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovieWithShowsResponse> listMoviesAtTheater(Long theaterId, String city, LocalDate date) {
        Theater theater = requireTheaterInCity(theaterId, city);
        List<ShowResponse> shows = showService.searchShows(new ShowSearchCriteria(
                theater.getCity(), null, theaterId, null, date, null, null, null));

        Map<Long, MovieWithShowsResponse> grouped = new LinkedHashMap<>();
        for (ShowResponse show : shows) {
            MovieWithShowsResponse entry = grouped.computeIfAbsent(show.getMovieId(), movieId -> {
                MovieWithShowsResponse response = new MovieWithShowsResponse();
                response.setId(movieId);
                response.setShows(new ArrayList<>());
                return response;
            });
            entry.getShows().add(show);
        }
        for (MovieWithShowsResponse entry : grouped.values()) {
            movieDao.findById(entry.getId()).ifPresent(movie -> {
                entry.setTitle(movie.getTitle());
                entry.setDurationMinutes(movie.getDurationMinutes());
                entry.setGenre(movie.getGenre());
                entry.setRating(movie.getRating());
            });
        }
        return List.copyOf(grouped.values());
    }

    @Override
    @Transactional(readOnly = true)
    public TheaterScheduleResponse getSchedule(Long theaterId, String city, LocalDate date) {
        LocalDate scheduleDate = CatalogDateRange.resolveDate(date);
        Theater theater = requireTheaterInCity(theaterId, city);
        List<ShowResponse> shows = showService.searchShows(new ShowSearchCriteria(
                theater.getCity(), null, theaterId, null, scheduleDate, null, null, null));

        Map<Long, TheaterScheduleResponse.ScreenScheduleResponse> screenMap = new LinkedHashMap<>();
        for (Screen screen : screenDao.findByTheater_IdOrderByScreenNumberAsc(theaterId)) {
            TheaterScheduleResponse.ScreenScheduleResponse screenSchedule =
                    new TheaterScheduleResponse.ScreenScheduleResponse();
            screenSchedule.setScreenId(screen.getId());
            screenSchedule.setName(screen.getName());
            screenSchedule.setScreenNumber(screen.getScreenNumber());
            screenSchedule.setShows(new ArrayList<>());
            screenMap.put(screen.getId(), screenSchedule);
        }
        for (ShowResponse show : shows) {
            TheaterScheduleResponse.ScreenScheduleResponse screenSchedule = screenMap.get(show.getScreenId());
            if (screenSchedule != null) {
                screenSchedule.getShows().add(show);
            }
        }

        TheaterScheduleResponse response = new TheaterScheduleResponse();
        response.setTheaterId(theaterId);
        response.setCity(theater.getCity());
        response.setDate(scheduleDate);
        response.setScreens(screenMap.values().stream()
                .filter(screen -> !screen.getShows().isEmpty())
                .toList());
        log.debug("Theater schedule loaded theaterId={} city={} date={} screenCount={} showCount={}",
                theaterId, theater.getCity(), scheduleDate, response.getScreens().size(), shows.size());
        return response;
    }

    private Theater requireTheaterInCity(Long theaterId, String city) {
        Theater theater = theaterDao.findById(theaterId)
                .orElseThrow(() -> new ResourceNotFoundException("Theater not found with id=" + theaterId));
        CatalogCityValidator.assertTheaterInCity(theater.getCity(), city);
        return theater;
    }

    private TheaterResponse toTheaterResponse(Theater theater, List<Screen> screens) {
        TheaterResponse response = new TheaterResponse();
        response.setId(theater.getId());
        response.setName(theater.getName());
        response.setAddress(theater.getAddress());
        response.setCity(theater.getCity());
        response.setTheaterType(theater.getTheaterType());
        response.setScreenCount(theater.getScreenCount());
        response.setDynamicPricingEnabled(theater.isDynamicPricingEnabled());
        response.setCancellationEnabled(theater.isCancellationEnabled());
        response.setCancellation(theater.isCancellationEnabled()
                ? CancellationAvailability.AVAILABLE
                : CancellationAvailability.NOT_AVAILABLE);
        response.setPriceRange(screenPriceRangeService.computeForTheater(theater.getId()));
        response.setScreens(screens.stream().map(screenResponseMapper::toResponse).toList());
        return response;
    }

    private void validateCreateRequest(TheaterCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Theater request body is required");
        }
        if (!StringUtils.hasText(request.getName())) {
            throw new ValidationException("Theater name is required");
        }
        if (!StringUtils.hasText(request.getAddress())) {
            throw new ValidationException("Theater address is required");
        }
        if (!StringUtils.hasText(request.getCity())) {
            throw new ValidationException("city is required");
        }
        if (request.getTheaterType() == null) {
            throw new ValidationException("Theater type is required (SINGLE_SCREEN or MULTIPLEX)");
        }
        if (request.getScreenCount() != null && request.getScreenCount() < 1) {
            throw new ValidationException("Screen count must be at least 1");
        }
        if (request.getTheaterType() == TheaterType.MULTIPLEX) {
            int count = request.getScreenCount() == null ? 0 : request.getScreenCount();
            if (count < 2) {
                throw new ValidationException("Multiplex theaters require screenCount >= 2");
            }
        }
    }

    private int resolveScreenCount(TheaterType type, Integer requestedCount) {
        if (type == TheaterType.SINGLE_SCREEN) {
            return 1;
        }
        return requestedCount;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
