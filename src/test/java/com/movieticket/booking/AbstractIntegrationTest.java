package com.movieticket.booking;

import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.theaters.entity.Screen;
import com.movieticket.booking.theaters.entity.Theater;
import com.movieticket.booking.commonutil.enums.SeatType;
import com.movieticket.booking.commonutil.enums.TheaterType;
import com.movieticket.booking.movies.dao.MovieDao;
import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.shows.dao.ShowDao;
import com.movieticket.booking.theaters.dao.ScreenDao;
import com.movieticket.booking.theaters.dao.TheaterDao;
import com.movieticket.booking.discounts.dao.DiscountCodeDao;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.commonutil.enums.PricingTier;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public abstract class AbstractIntegrationTest {

    private static final BigDecimal REGULAR_BASE_PRICE = new BigDecimal("200.00");
    private static final BigDecimal GOLD_BASE_PRICE = new BigDecimal("300.00");
    private static final BigDecimal PLATINUM_BASE_PRICE = new BigDecimal("400.00");

    @Autowired
    private MovieDao movieDao;
    @Autowired
    private TheaterDao theaterDao;
    @Autowired
    private ScreenDao screenDao;
    @Autowired
    private ShowDao showDao;
    @Autowired
    private SeatDao seatDao;
    @Autowired
    private DiscountCodeDao discountCodeDao;

    protected SeededData seedShowAndSeat() {
        return seedShowAndSeat(SeatType.REGULAR, defaultFutureShowTimeToday());
    }

    protected SeededData seedShowAndSeat(SeatType seatType) {
        return seedShowAndSeat(seatType, defaultFutureShowTimeToday());
    }

    protected SeededData seedShowAndSeat(SeatType seatType, LocalDateTime startTime) {
        Movie movie = new Movie();
        movie.setTitle("Test Movie " + UUID.randomUUID());
        movie.setDurationMinutes(120);
        movie.setGenre("Action");
        movie = movieDao.save(movie);

        Theater theater = new Theater();
        theater.setName("Test Theater " + UUID.randomUUID());
        theater.setAddress("Test Address, City");
        theater.setCity("Mumbai");
        theater.setTheaterType(TheaterType.SINGLE_SCREEN);
        theater.setScreenCount(1);
        theater = theaterDao.save(theater);

        Screen screen = new Screen();
        screen.setTheater(theater);
        screen.setScreenNumber(1);
        screen.setName("Screen 1");
        screen = screenDao.save(screen);

        Show show = new Show();
        show.setMovie(movie);
        show.setTheater(theater);
        show.setScreen(screen);
        show.setStartTime(startTime);
        show.setPrice(basePriceFor(seatType));
        show = showDao.save(show);

        Seat seat = buildSeat(theater, screen, "A", 1, seatType);
        seat = seatDao.save(seat);

        return new SeededData(show.getId(), seat.getId(), movie.getId(), theater.getId(), screen.getId());
    }

    protected SeededData seedAdditionalShowOnSameScreen(SeededData base, LocalDateTime startTime) {
        Movie movie = new Movie();
        movie.setTitle("Test Movie " + UUID.randomUUID());
        movie.setDurationMinutes(120);
        movie.setGenre("Drama");
        movie = movieDao.save(movie);

        Theater theater = theaterDao.findById(base.theaterId()).orElseThrow();
        Screen screen = screenDao.findById(base.screenId()).orElseThrow();

        Show show = new Show();
        show.setMovie(movie);
        show.setTheater(theater);
        show.setScreen(screen);
        show.setStartTime(startTime);
        show.setPrice(REGULAR_BASE_PRICE);
        show = showDao.save(show);

        return new SeededData(show.getId(), null, movie.getId(), base.theaterId(), base.screenId());
    }

    protected SeededData seedCancellableShowAndSeat() {
        return seedShowAndSeat(SeatType.REGULAR, LocalDateTime.now().plusHours(6));
    }

    protected TwoSeatData seedShowWithTwoSeats() {
        SeededData base = seedShowAndSeat();
        Theater theater = theaterDao.findById(base.theaterId()).orElseThrow();
        Screen screen = screenDao.findById(base.screenId()).orElseThrow();
        Seat secondSeat = buildSeat(theater, screen, "A", 2, SeatType.REGULAR);
        secondSeat = seatDao.save(secondSeat);
        return new TwoSeatData(base.showId(), base.seatId(), secondSeat.getId(), base.movieId(), base.theaterId(),
                base.screenId());
    }

    protected Long seedSeatInDifferentTheater() {
        Theater otherTheater = new Theater();
        otherTheater.setName("Other Theater " + UUID.randomUUID());
        otherTheater.setAddress("Other Address");
        otherTheater.setCity("Mumbai");
        otherTheater.setTheaterType(TheaterType.SINGLE_SCREEN);
        otherTheater.setScreenCount(1);
        otherTheater = theaterDao.save(otherTheater);

        Screen otherScreen = new Screen();
        otherScreen.setTheater(otherTheater);
        otherScreen.setScreenNumber(1);
        otherScreen.setName("Screen 1");
        otherScreen = screenDao.save(otherScreen);

        Seat seat = buildSeat(otherTheater, otherScreen, "B", 1, SeatType.REGULAR);
        seat = seatDao.save(seat);
        return seat.getId();
    }

    protected void setShowStartTime(Long showId, LocalDateTime startTime) {
        Show show = showDao.findById(showId).orElseThrow();
        show.setStartTime(startTime);
        showDao.save(show);
    }

    protected String bookingRequestJson(String userReference, Long showId, Long seatId,
                                        String paymentGateway, String simulateFailure) {
        return bookingRequestJson(userReference, showId, seatId, paymentGateway, simulateFailure, null);
    }

    protected String bookingRequestJson(String userReference, Long showId, Long seatId,
                                        String paymentGateway, String simulateFailure, String discountCode) {
        String discountField = discountCode == null ? "" : ",\n  \"discountCode\": \"" + discountCode + "\"";
        return """
                {
                  "userReference": "%s",
                  "showId": %d,
                  "seatId": %d,
                  "paymentGateway": "%s",
                  "simulateFailure": "%s"%s
                }
                """.formatted(userReference, showId, seatId, paymentGateway, simulateFailure, discountField);
    }

    protected void enableDynamicPricing(Long theaterId) {
        Theater theater = theaterDao.findById(theaterId).orElseThrow();
        theater.setDynamicPricingEnabled(true);
        theaterDao.save(theater);
    }

    protected void enableCancellation(Long theaterId) {
        Theater theater = theaterDao.findById(theaterId).orElseThrow();
        theater.setCancellationEnabled(true);
        theaterDao.save(theater);
    }

    protected void seedDiscountCode(String code, BigDecimal discountPercent) {
        DiscountCode discountCode = new DiscountCode();
        discountCode.setCode(code);
        discountCode.setDiscountType(com.movieticket.booking.commonutil.enums.DiscountType.PERCENT_ON_TICKET);
        discountCode.setDiscountPercent(discountPercent);
        discountCode.setActive(true);
        discountCodeDao.save(discountCode);
    }

    protected void seedDiscountCode(DiscountCode discountCode) {
        discountCodeDao.save(discountCode);
    }

    protected String multiSeatBookingJson(String userReference, Long showId, Long firstSeatId, Long secondSeatId,
                                         String paymentGateway, String simulateFailure, String discountCode) {
        String discountField = discountCode == null ? "" : ",\n  \"discountCode\": \"" + discountCode + "\"";
        return """
                {
                  "userReference": "%s",
                  "showId": %d,
                  "seatIds": [%d, %d],
                  "paymentGateway": "%s",
                  "simulateFailure": "%s"%s
                }
                """.formatted(userReference, showId, firstSeatId, secondSeatId, paymentGateway, simulateFailure,
                discountField);
    }

    protected ThreeSeatData seedShowWithThreeSeats() {
        TwoSeatData two = seedShowWithTwoSeats();
        Theater theater = theaterDao.findById(two.theaterId()).orElseThrow();
        Screen screen = screenDao.findById(two.screenId()).orElseThrow();
        Seat thirdSeat = buildSeat(theater, screen, "A", 3, SeatType.REGULAR);
        thirdSeat = seatDao.save(thirdSeat);
        return new ThreeSeatData(two.showId(), two.firstSeatId(), two.secondSeatId(), thirdSeat.getId(),
                two.movieId(), two.theaterId(), two.screenId());
    }

    protected void applyStandardPricingSnapshot(Booking booking) {
        booking.setTicketCount(1);
        booking.setTicketPriceBeforeDiscount(new BigDecimal("200.00"));
        booking.setTicketPriceAfterDiscount(new BigDecimal("200.00"));
        booking.setConvenienceFee(new BigDecimal("18.50"));
        booking.setGstOnTicket(new BigDecimal("36.00"));
        booking.setGstOnConvenienceFee(new BigDecimal("3.33"));
        booking.setTotalPrice(new BigDecimal("257.83"));
        booking.setPricingTier(PricingTier.REGULAR);
        booking.setWeekendSurgeApplied(false);
    }

    protected LocalDateTime nextSaturdayAt(int hour) {
        LocalDateTime candidate = LocalDateTime.now().plusDays(1).withHour(hour).withMinute(0).withSecond(0).withNano(0);
        while (candidate.getDayOfWeek() != java.time.DayOfWeek.SATURDAY) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    /** Future showtime that stays on today's calendar date (for city/date-scoped catalog tests). */
    protected LocalDateTime defaultFutureShowTimeToday() {
        LocalDateTime candidate = LocalDateTime.now().plusHours(2);
        if (candidate.toLocalDate().equals(LocalDate.now())) {
            return candidate;
        }
        LocalDateTime endOfToday = LocalDate.now().atTime(23, 59, 0);
        if (endOfToday.isAfter(LocalDateTime.now())) {
            return endOfToday;
        }
        return LocalDateTime.now().plusMinutes(5);
    }

    private Seat buildSeat(Theater theater, Screen screen, String row, int number, SeatType seatType) {
        Seat seat = new Seat();
        seat.setTheater(theater);
        seat.setScreen(screen);
        seat.setRowLabel(row);
        seat.setSeatNumber(number);
        seat.setSeatType(seatType);
        seat.setBasePrice(basePriceFor(seatType));
        return seat;
    }

    private BigDecimal basePriceFor(SeatType seatType) {
        return switch (seatType) {
            case GOLD -> GOLD_BASE_PRICE;
            case PLATINUM -> PLATINUM_BASE_PRICE;
            case REGULAR -> REGULAR_BASE_PRICE;
        };
    }

    protected record SeededData(Long showId, Long seatId, Long movieId, Long theaterId, Long screenId) {
    }

    protected record TwoSeatData(Long showId, Long firstSeatId, Long secondSeatId, Long movieId, Long theaterId,
                                 Long screenId) {
    }

    protected record ThreeSeatData(Long showId, Long firstSeatId, Long secondSeatId, Long thirdSeatId,
                                   Long movieId, Long theaterId, Long screenId) {
    }
}
