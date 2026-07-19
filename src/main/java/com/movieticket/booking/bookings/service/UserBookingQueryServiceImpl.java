package com.movieticket.booking.bookings.service;
import com.movieticket.booking.commonutil.constant.EventFilterConstants;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dto.UserBookingSummaryResponse;
import com.movieticket.booking.bookings.dto.UserBookingsResponse;
import com.movieticket.booking.bookings.dto.BookingTicketResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.bookings.service.UserBookingQueryService;
import com.movieticket.booking.commonutil.util.ShowTimeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserBookingQueryServiceImpl implements UserBookingQueryService {

    private static final Logger log = LoggerFactory.getLogger(UserBookingQueryServiceImpl.class);

    private static final String ONGOING_FILTER = "ongoing";

    private final BookingDao bookingDao;
    private final BookingTicketMapper bookingTicketMapper;

    public UserBookingQueryServiceImpl(BookingDao bookingDao, BookingTicketMapper bookingTicketMapper) {
        this.bookingDao = bookingDao;
        this.bookingTicketMapper = bookingTicketMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserBookingsResponse listBookingsForUser(String userReference, String eventFilter) {
        if (!StringUtils.hasText(userReference)) {
            throw new ValidationException("userReference is required");
        }

        LocalDateTime now = LocalDateTime.now();
        List<Booking> bookings;
        String resolvedFilter;

        if (EventFilterConstants.UPCOMING_EVENTS.equalsIgnoreCase(eventFilter)) {
            bookings = bookingDao.findUpcomingByUserReference(userReference, now);
            resolvedFilter = EventFilterConstants.UPCOMING_EVENTS;
        } else if (eventFilter == null || eventFilter.isBlank()) {
            bookings = bookingDao.findOngoingCandidatesByUserReference(userReference, now).stream()
                    .filter(booking -> isOngoing(booking, now))
                    .toList();
            resolvedFilter = ONGOING_FILTER;
        } else {
            throw new ValidationException("Unsupported eventFilter value: " + eventFilter);
        }

        UserBookingsResponse response = new UserBookingsResponse();
        response.setUserReference(userReference);
        response.setEventFilter(resolvedFilter);
        Map<Long, List<BookingTicketResponse>> ticketsByBookingId =
                bookingTicketMapper.resolveTicketsByBookingId(bookings);
        response.setBookings(bookings.stream()
                .map(booking -> toSummary(booking, ticketsByBookingId.get(booking.getId())))
                .toList());
        log.debug("User bookings listed eventFilter={} resultCount={}", resolvedFilter, bookings.size());
        return response;
    }

    private boolean isOngoing(Booking booking, LocalDateTime now) {
        Show show = booking.getShow();
        LocalDateTime endTime = ShowTimeUtil.showEndTime(
                show.getStartTime(), show.getMovie().getDurationMinutes());
        return !now.isBefore(show.getStartTime()) && now.isBefore(endTime);
    }

    private UserBookingSummaryResponse toSummary(Booking booking, List<BookingTicketResponse> tickets) {
        Show show = booking.getShow();
        Movie movie = show.getMovie();

        UserBookingSummaryResponse summary = new UserBookingSummaryResponse();
        summary.setBookingId(booking.getId());
        summary.setStatus(booking.getStatus());
        summary.setMovieTitle(movie.getTitle());
        summary.setTheaterName(show.getTheater().getName());
        summary.setShowStartTime(show.getStartTime());
        summary.setShowEndTime(ShowTimeUtil.showEndTime(show.getStartTime(), movie.getDurationMinutes()));
        summary.setSeatLabel(tickets.stream()
                .map(BookingTicketResponse::getSeatLabel)
                .collect(Collectors.joining(", ")));
        summary.setPricingTier(booking.getPricingTier());
        summary.setTotalPrice(booking.getTotalPrice());
        return summary;
    }
}
