package com.movieticket.booking.mock.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.movieticket.booking.commonutil.enums.TheaterType;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.dto.DiscountCodeResponse;
import com.movieticket.booking.discounts.service.DiscountCodeAdminService;
import com.movieticket.booking.mock.dto.MockAdminSeedResponse;
import com.movieticket.booking.mock.loader.MockDataLoader;
import com.movieticket.booking.mock.model.MockDataModels.DiscountCodeDefinition;
import com.movieticket.booking.mock.model.MockDataModels.DiscountCodesFile;
import com.movieticket.booking.mock.model.MockDataModels.LocationDefinition;
import com.movieticket.booking.mock.model.MockDataModels.LocationsFile;
import com.movieticket.booking.mock.model.MockDataModels.MovieDefinition;
import com.movieticket.booking.mock.model.MockDataModels.MoviesFile;
import com.movieticket.booking.mock.model.MockDataModels.TheaterDefinition;
import com.movieticket.booking.mock.model.MockDataModels.TheatersFile;
import com.movieticket.booking.mock.registry.MockSeedRegistry;
import com.movieticket.booking.mock.seat.MockSeatLayoutGenerator;
import com.movieticket.booking.movies.dto.MovieCreateRequest;
import com.movieticket.booking.movies.dto.MovieResponse;
import com.movieticket.booking.movies.service.MovieService;
import com.movieticket.booking.seats.dto.BulkSeatCreateRequest;
import com.movieticket.booking.seats.service.SeatBulkService;
import com.movieticket.booking.shows.dto.ShowCreateRequest;
import com.movieticket.booking.shows.dto.ShowResponse;
import com.movieticket.booking.shows.service.ShowService;
import com.movieticket.booking.theaters.dto.ScreenResponse;
import com.movieticket.booking.theaters.dto.TheaterCreateRequest;
import com.movieticket.booking.theaters.dto.TheaterResponse;
import com.movieticket.booking.theaters.service.TheaterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MockAdminConfigService {

    private static final Logger log = LoggerFactory.getLogger(MockAdminConfigService.class);

    private final MockDataLoader mockDataLoader;
    private final MockSeedRegistry mockSeedRegistry;
    private final MockSeatLayoutGenerator seatLayoutGenerator;
    private final MovieService movieService;
    private final TheaterService theaterService;
    private final SeatBulkService seatBulkService;
    private final ShowService showService;
    private final DiscountCodeAdminService discountCodeAdminService;

    public MockAdminConfigService(MockDataLoader mockDataLoader,
                                  MockSeedRegistry mockSeedRegistry,
                                  MockSeatLayoutGenerator seatLayoutGenerator,
                                  MovieService movieService,
                                  TheaterService theaterService,
                                  SeatBulkService seatBulkService,
                                  ShowService showService,
                                  DiscountCodeAdminService discountCodeAdminService) {
        this.mockDataLoader = mockDataLoader;
        this.mockSeedRegistry = mockSeedRegistry;
        this.seatLayoutGenerator = seatLayoutGenerator;
        this.movieService = movieService;
        this.theaterService = theaterService;
        this.seatBulkService = seatBulkService;
        this.showService = showService;
        this.discountCodeAdminService = discountCodeAdminService;
    }

    @Transactional
    public MockAdminSeedResponse seedAdminConfigs(boolean force) {
        if (mockSeedRegistry.isAdminSeeded() && !force) {
            throw new ValidationException("Mock admin configs already seeded. Pass force=true to re-run.");
        }
        if (force) {
            mockSeedRegistry.reset();
        }
        seatLayoutGenerator.resetCounters();

        LocationsFile locations = mockDataLoader.load("admin/locations.json", new TypeReference<>() {});
        MoviesFile movies = mockDataLoader.load("admin/movies.json", new TypeReference<>() {});
        TheatersFile theaters = mockDataLoader.load("admin/theaters.json", new TypeReference<>() {});
        DiscountCodesFile discountCodes = mockDataLoader.load("admin/discount-codes.json", new TypeReference<>() {});

        List<Long> movieIds = seedMovies(movies.movies());
        int screensSeeded = 0;
        int showsCreated = 0;

        for (TheaterDefinition theaterDef : theaters.theaters()) {
            TheaterResponse theater = createTheater(theaterDef);
            mockSeedRegistry.registerTheater(theaterDef.key(), theater.getId());

            for (ScreenResponse screen : theater.getScreens()) {
                BulkSeatCreateRequest layout = seatLayoutGenerator.buildLayout(theaterDef, screen.getScreenNumber());
                seatBulkService.createSeatsBulk(theater.getId(), screen.getId(), layout);
                screensSeeded++;

                showsCreated += seedShowsForScreen(theaterDef.key(), theater.getId(), screen.getId(), movieIds);
            }
        }

        int discountCodesCreated = seedDiscountCodes(discountCodes.discountCodes());
        mockSeedRegistry.markAdminSeeded();

        MockAdminSeedResponse response = new MockAdminSeedResponse();
        response.setStatus("COMPLETED");
        response.setMoviesCreated(movieIds.size());
        response.setTheatersCreated(theaters.theaters().size());
        response.setScreensSeeded(screensSeeded);
        response.setShowsCreated(showsCreated);
        response.setDiscountCodesCreated(discountCodesCreated);
        response.setCities(locations.locations().stream().map(LocationDefinition::city).toList());
        response.setTheaterKeys(mockSeedRegistry.getTheaterIdsByKey());
        log.info("Mock admin seed completed movies={} theaters={} screens={} shows={} discounts={}",
                movieIds.size(), theaters.theaters().size(), screensSeeded, showsCreated, discountCodesCreated);
        return response;
    }

    private List<Long> seedMovies(List<MovieDefinition> definitions) {
        List<Long> movieIds = new ArrayList<>();
        for (MovieDefinition definition : definitions) {
            MovieCreateRequest request = new MovieCreateRequest();
            request.setTitle(definition.title());
            request.setDurationMinutes(definition.durationMinutes());
            request.setGenre(definition.genre());
            request.setRating(definition.rating());
            MovieResponse movie = movieService.createMovie(request);
            movieIds.add(movie.getId());
            mockSeedRegistry.addMovieId(movie.getId());
        }
        return movieIds;
    }

    private TheaterResponse createTheater(TheaterDefinition definition) {
        TheaterCreateRequest request = new TheaterCreateRequest();
        request.setName(definition.name());
        request.setAddress(definition.address());
        request.setCity(definition.city());
        request.setTheaterType(definition.theaterType());
        if (definition.theaterType() == TheaterType.MULTIPLEX) {
            request.setScreenCount(definition.screenCount());
        }
        request.setCancellationEnabled(definition.cancellationEnabled());
        request.setDynamicPricingEnabled(definition.dynamicPricingEnabled());
        return theaterService.createTheater(request);
    }

    private int seedShowsForScreen(String theaterKey, Long theaterId, Long screenId, List<Long> movieIds) {
        int created = 0;
        int screenOffset = (int) (screenId % Math.max(movieIds.size(), 1));
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        int[] sameDayHours = {10, 14, 18, 21};
        for (int slot = 0; slot < sameDayHours.length; slot++) {
            created += createShow(theaterKey, theaterId, screenId,
                    movieIds.get((screenOffset + slot) % movieIds.size()),
                    tomorrow.atTime(sameDayHours[slot], 0));
        }

        LocalDate dayAfter = tomorrow.plusDays(1);
        created += createShow(theaterKey, theaterId, screenId,
                movieIds.get((screenOffset + 4) % movieIds.size()), dayAfter.atTime(14, 0));
        created += createShow(theaterKey, theaterId, screenId,
                movieIds.get((screenOffset + 5) % movieIds.size()), dayAfter.atTime(18, 0));

        LocalDate nextSaturday = nextSaturday(LocalDate.now());
        created += createShow(theaterKey, theaterId, screenId,
                movieIds.get((screenOffset + 6) % movieIds.size()), nextSaturday.atTime(14, 0));
        created += createShow(theaterKey, theaterId, screenId,
                movieIds.get((screenOffset + 7) % movieIds.size()), nextSaturday.atTime(18, 0));

        LocalDate nextSunday = nextSaturday.plusDays(1);
        created += createShow(theaterKey, theaterId, screenId,
                movieIds.get((screenOffset + 8) % movieIds.size()), nextSunday.atTime(18, 0));

        return created;
    }

    private int createShow(String theaterKey, Long theaterId, Long screenId, Long movieId, LocalDateTime startTime) {
        ShowCreateRequest request = new ShowCreateRequest();
        request.setMovieId(movieId);
        request.setTheaterId(theaterId);
        request.setScreenId(screenId);
        request.setStartTime(startTime);
        ShowResponse show = showService.createShow(request);
        mockSeedRegistry.addShowId(theaterKey, show.getId());
        return 1;
    }

    private LocalDate nextSaturday(LocalDate from) {
        LocalDate candidate = from.plusDays(1);
        while (candidate.getDayOfWeek() != DayOfWeek.SATURDAY) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    private int seedDiscountCodes(List<DiscountCodeDefinition> definitions) {
        int created = 0;
        for (DiscountCodeDefinition definition : definitions) {
            DiscountCodeCreateRequest request = new DiscountCodeCreateRequest();
            request.setCode(definition.code());
            request.setDiscountType(definition.discountType());
            request.setDiscountPercent(definition.discountPercent());
            request.setFlatAmount(definition.flatAmount());
            request.setMinTickets(definition.minTickets());
            request.setMinBillAmount(definition.minBillAmount());
            request.setFreeTicketCount(definition.freeTicketCount());
            request.setDescription(definition.description());
            request.setCriteria(definition.criteria());
            request.setActive(definition.active() == null || definition.active());
            request.setValidFrom(LocalDateTime.now().minusDays(1));
            request.setValidTo(LocalDateTime.now().plusYears(1));
            DiscountCodeResponse response = discountCodeAdminService.createDiscountCode(request);
            mockSeedRegistry.addDiscountCodeId(response.getId());
            created++;
        }
        return created;
    }
}
