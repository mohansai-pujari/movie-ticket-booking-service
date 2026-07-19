package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingConfirmationServiceImpl implements BookingConfirmationService {

    private static final Logger log = LoggerFactory.getLogger(BookingConfirmationServiceImpl.class);

    private final BookingDao bookingDao;
    private final ShowSeatService showSeatService;

    public BookingConfirmationServiceImpl(BookingDao bookingDao, ShowSeatService showSeatService) {
        this.bookingDao = bookingDao;
        this.showSeatService = showSeatService;
    }

    @Override
    @Transactional
    public void confirmBooking(Booking booking, Long showId, List<Long> seatIds) {
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingDao.save(booking);
        showSeatService.confirmSeats(showId, seatIds, booking);
        log.debug("Booking confirmed bookingId={} showId={} seatCount={}",
                booking.getId(), showId, seatIds.size());
    }
}
