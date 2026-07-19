package com.movieticket.booking.seats.service;
import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.shows.dao.ShowDao;
import com.movieticket.booking.seats.dao.ShowSeatDao;
import com.movieticket.booking.seats.dto.ShowSeatResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.seats.entity.ShowSeat;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.SeatUnavailableException;
import com.movieticket.booking.pricing.service.PricingService;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ShowSeatServiceImpl implements ShowSeatService {

    private static final Logger log = LoggerFactory.getLogger(ShowSeatServiceImpl.class);
    private static final ConcurrentHashMap<Long, Object> INIT_LOCKS = new ConcurrentHashMap<>();

    private final ShowDao showDao;
    private final SeatDao seatDao;
    private final ShowSeatDao showSeatDao;
    private final BookingDao bookingDao;
    private final BookingProperties bookingProperties;
    private final PricingService pricingService;
    private final ShowSeatService self;

    public ShowSeatServiceImpl(ShowDao showDao, SeatDao seatDao, ShowSeatDao showSeatDao,
                               BookingDao bookingDao, BookingProperties bookingProperties,
                               PricingService pricingService,
                               @Lazy ShowSeatService self) {
        this.showDao = showDao;
        this.seatDao = seatDao;
        this.showSeatDao = showSeatDao;
        this.bookingDao = bookingDao;
        this.bookingProperties = bookingProperties;
        this.pricingService = pricingService;
        this.self = self;
    }

    @Override
    @Transactional
    public List<ShowSeatResponse> getSeatMap(Long showId) {
        self.ensureInitialized(showId);
        Show show = showDao.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id=" + showId));
        List<ShowSeatResponse> seatMap = showSeatDao.findByShow_Id(showId).stream()
                .map(showSeat -> toResponse(show, showSeat))
                .toList();
        log.debug("Seat map loaded showId={} seatCount={}", showId, seatMap.size());
        return seatMap;
    }

    @Override
    @Transactional
    public ShowSeat lockSeat(Long showId, Long seatId) {
        self.ensureInitialized(showId);
        ShowSeat showSeat = loadSeatForUpdate(showId, seatId);

        if (showSeat.getStatus() != ShowSeatStatus.AVAILABLE) {
            throw new SeatUnavailableException("Seat is not available for showId=" + showId + " seatId=" + seatId);
        }

        showSeat.setStatus(ShowSeatStatus.HELD);
        showSeat.setHoldExpiresAt(LocalDateTime.now().plusMinutes(bookingProperties.getHoldTtlMinutes()));
        showSeat.setBooking(null);
        log.debug("Seat locked showId={} seatId={}", showId, seatId);
        return showSeatDao.save(showSeat);
    }

    @Override
    @Transactional
    public void assignBooking(Long showId, Long seatId, Booking booking) {
        ShowSeat showSeat = loadSeatForUpdate(showId, seatId);
        if (showSeat.getStatus() != ShowSeatStatus.HELD) {
            throw new SeatUnavailableException("Seat must be HELD before assigning booking for showId=" + showId + " seatId=" + seatId);
        }
        showSeat.setBooking(booking);
        showSeatDao.save(showSeat);
        log.debug("Booking assigned to held seat showId={} seatId={} bookingId={}", showId, seatId, booking.getId());
    }

    @Override
    @Transactional
    public void extendHoldForPayment(Long showId, Long seatId) {
        ShowSeat showSeat = loadSeatForUpdate(showId, seatId);
        if (showSeat.getStatus() != ShowSeatStatus.HELD) {
            throw new SeatUnavailableException("Seat hold expired or no longer held for showId=" + showId + " seatId=" + seatId);
        }
        showSeat.setHoldExpiresAt(LocalDateTime.now().plusMinutes(bookingProperties.getHoldTtlMinutes()));
        showSeatDao.save(showSeat);
        log.debug("Hold extended for payment showId={} seatId={}", showId, seatId);
    }

    @Override
    @Transactional
    public void releaseSeat(Long showId, Long seatId) {
        showSeatDao.findByShowIdAndSeatIdForUpdate(showId, seatId).ifPresent(showSeat -> {
            if (showSeat.getStatus() != ShowSeatStatus.HELD) {
                log.debug("Skipping seat release — not HELD showId={} seatId={} status={}",
                        showId, seatId, showSeat.getStatus());
                return;
            }
            showSeat.setStatus(ShowSeatStatus.AVAILABLE);
            showSeat.setHoldExpiresAt(null);
            showSeat.setBooking(null);
            showSeatDao.save(showSeat);
            log.debug("Seat released showId={} seatId={}", showId, seatId);
        });
    }

    @Override
    @Transactional
    public void cancelBookedSeat(Long showId, Long seatId, Booking booking) {
        ShowSeat showSeat = loadSeatForUpdate(showId, seatId);
        if (showSeat.getStatus() != ShowSeatStatus.BOOKED) {
            throw new SeatUnavailableException(
                    "Seat is not booked for cancellation showId=" + showId + " seatId=" + seatId);
        }
        if (showSeat.getBooking() != null && !showSeat.getBooking().getId().equals(booking.getId())) {
            throw new SeatUnavailableException(
                    "Seat is booked by another booking showId=" + showId + " seatId=" + seatId);
        }
        showSeat.setStatus(ShowSeatStatus.AVAILABLE);
        showSeat.setHoldExpiresAt(null);
        showSeat.setBooking(null);
        showSeatDao.save(showSeat);
        log.info("Booked seat cancelled showId={} seatId={} bookingId={}", showId, seatId, booking.getId());
    }

    @Override
    @Transactional
    public void confirmSeat(Long showId, Long seatId, Booking booking) {
        ShowSeat showSeat = loadSeatForUpdate(showId, seatId);
        if (showSeat.getStatus() != ShowSeatStatus.HELD) {
            throw new SeatUnavailableException("Seat hold expired or no longer held for showId=" + showId + " seatId=" + seatId);
        }
        if (showSeat.getBooking() != null && !showSeat.getBooking().getId().equals(booking.getId())) {
            throw new SeatUnavailableException("Seat is held by another booking for showId=" + showId + " seatId=" + seatId);
        }
        showSeat.setStatus(ShowSeatStatus.BOOKED);
        showSeat.setHoldExpiresAt(null);
        showSeat.setBooking(booking);
        showSeatDao.save(showSeat);
        log.info("Seat confirmed showId={} seatId={} bookingId={}", showId, seatId, booking.getId());
    }

    @Override
    @Transactional
    public int releaseExpiredHolds() {
        List<ShowSeat> expired = showSeatDao.findByStatusAndHoldExpiresAtBefore(
                ShowSeatStatus.HELD, LocalDateTime.now());
        int released = 0;
        for (ShowSeat showSeat : expired) {
            if (showSeat.getBooking() != null
                    && showSeat.getBooking().getStatus() == BookingStatus.PAYMENT_PENDING) {
                continue;
            }
            showSeat.setStatus(ShowSeatStatus.AVAILABLE);
            showSeat.setHoldExpiresAt(null);
            if (showSeat.getBooking() != null) {
                showSeat.getBooking().setStatus(BookingStatus.EXPIRED);
                bookingDao.save(showSeat.getBooking());
            }
            showSeat.setBooking(null);
            showSeatDao.save(showSeat);
            released++;
            log.warn("Expired hold released showId={} seatId={}",
                    showSeat.getShow().getId(), showSeat.getSeat().getId());
        }
        return released;
    }

    @Override
    @Transactional
    public void lockSeats(Long showId, List<Long> seatIds) {
        for (Long seatId : seatIds) {
            lockSeat(showId, seatId);
        }
    }

    @Override
    @Transactional
    public void assignBookingToSeats(Long showId, List<Long> seatIds, Booking booking) {
        for (Long seatId : seatIds) {
            assignBooking(showId, seatId, booking);
        }
    }

    @Override
    @Transactional
    public void extendHoldForPaymentSeats(Long showId, List<Long> seatIds) {
        for (Long seatId : seatIds) {
            extendHoldForPayment(showId, seatId);
        }
    }

    @Override
    @Transactional
    public void releaseSeats(Long showId, List<Long> seatIds) {
        for (Long seatId : seatIds) {
            releaseSeat(showId, seatId);
        }
    }

    @Override
    @Transactional
    public void confirmSeats(Long showId, List<Long> seatIds, Booking booking) {
        for (Long seatId : seatIds) {
            confirmSeat(showId, seatId, booking);
        }
    }

    @Override
    @Transactional
    public void cancelBookedSeats(Long showId, List<Long> seatIds, Booking booking) {
        for (Long seatId : seatIds) {
            cancelBookedSeat(showId, seatId, booking);
        }
    }

    @Override
    @Transactional
    public void ensureInitialized(Long showId) {
        synchronized (initLock(showId)) {
            Show show = showDao.findById(showId)
                    .orElseThrow(() -> new ResourceNotFoundException("Show not found with id=" + showId));
            List<Seat> screenSeats = seatDao.findByScreen_IdOrderByRowLabelAscSeatNumberAsc(show.getScreen().getId());
            for (Seat seat : screenSeats) {
                if (showSeatDao.findByShow_IdAndSeat_Id(showId, seat.getId()).isEmpty()) {
                    ShowSeat showSeat = new ShowSeat();
                    showSeat.setShow(show);
                    showSeat.setSeat(seat);
                    showSeat.setStatus(ShowSeatStatus.AVAILABLE);
                    try {
                        showSeatDao.save(showSeat);
                    } catch (DataIntegrityViolationException ex) {
                        log.debug("Show seat already initialized by concurrent request showId={} seatId={}",
                                showId, seat.getId());
                    }
                }
            }
        }
    }

    private ShowSeatResponse toResponse(Show show, ShowSeat showSeat) {
        Seat seat = showSeat.getSeat();
        ShowSeatResponse response = new ShowSeatResponse();
        response.setSeatId(seat.getId());
        response.setRowLabel(seat.getRowLabel());
        response.setSeatNumber(seat.getSeatNumber());
        response.setSeatLabel(seat.getSeatLabel());
        response.setSeatCategory(seat.getSeatType().name());
        response.setBasePrice(seat.getBasePrice());
        response.setStatus(showSeat.getStatus());
        response.setPricing(pricingService.calculateSeatPreview(show, seat));
        return response;
    }

    private Object initLock(Long showId) {
        return INIT_LOCKS.computeIfAbsent(showId, ignored -> new Object());
    }

    private ShowSeat loadSeatForUpdate(Long showId, Long seatId) {
        try {
            return showSeatDao.findByShowIdAndSeatIdForUpdate(showId, seatId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Show seat not found for showId=" + showId + " seatId=" + seatId));
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new SeatUnavailableException(
                    "Seat is not available for showId=" + showId + " seatId=" + seatId);
        }
    }
}
