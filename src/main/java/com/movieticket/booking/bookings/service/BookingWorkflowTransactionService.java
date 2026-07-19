package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dao.BookingSeatDao;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.bookings.entity.BookingSeat;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.payment.service.PaymentService;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class BookingWorkflowTransactionService {

    private static final Logger log = LoggerFactory.getLogger(BookingWorkflowTransactionService.class);

    private final BookingDao bookingDao;
    private final BookingSeatDao bookingSeatDao;
    private final ShowSeatService showSeatService;
    private final PaymentService paymentService;

    public BookingWorkflowTransactionService(BookingDao bookingDao, BookingSeatDao bookingSeatDao,
                                             ShowSeatService showSeatService, PaymentService paymentService) {
        this.bookingDao = bookingDao;
        this.bookingSeatDao = bookingSeatDao;
        this.showSeatService = showSeatService;
        this.paymentService = paymentService;
    }

    @Transactional
    public Booking lockSeatAndCreateBooking(BookingWorkflowContext context) {
        List<Long> seatIds = context.getSeatIds();
        showSeatService.lockSeats(context.getRequest().getShowId(), seatIds);

        Booking booking = new Booking();
        booking.setUserReference(context.getRequest().getUserReference());
        booking.setShow(context.getShow());
        booking.setSeat(context.getSeat());
        booking.setStatus(BookingStatus.SEAT_HELD);
        BookingPricingMapper.applyPriceBreakdown(booking, context.getPriceBreakdown());
        if (StringUtils.hasText(context.getIdempotencyKey())) {
            booking.setIdempotencyKey(context.getIdempotencyKey());
        }

        Booking saved = bookingDao.save(booking);
        for (Seat seat : context.getSeats()) {
            BookingSeat bookingSeat = new BookingSeat();
            bookingSeat.setBooking(saved);
            bookingSeat.setSeat(seat);
            bookingSeatDao.save(bookingSeat);
        }

        context.setBooking(saved);
        showSeatService.assignBookingToSeats(context.getRequest().getShowId(), seatIds, saved);
        log.debug("Booking record created with held seats bookingId={} showId={} seatCount={}",
                saved.getId(), context.getRequest().getShowId(), seatIds.size());
        return saved;
    }

    @Transactional
    public void markPaymentPending(Booking booking, Long showId, List<Long> seatIds) {
        booking.setStatus(BookingStatus.PAYMENT_PENDING);
        bookingDao.save(booking);
        showSeatService.extendHoldForPaymentSeats(showId, seatIds);
        log.debug("Booking marked payment pending bookingId={} showId={}", booking.getId(), showId);
    }

    @Transactional
    public void recordPaymentSuccess(Booking booking, PaymentResult result) {
        paymentService.savePayment(booking, result);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordPaymentFailure(Booking booking, PaymentResult result) {
        Booking managed = bookingDao.findById(booking.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id=" + booking.getId()));
        managed.setStatus(BookingStatus.PAYMENT_FAILED);
        bookingDao.save(managed);
        paymentService.savePayment(managed, result);
        booking.setStatus(BookingStatus.PAYMENT_FAILED);
    }
}
