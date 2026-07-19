package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dao.BookingSeatDao;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import com.movieticket.booking.commonutil.exception.BookingNotCancellableException;
import com.movieticket.booking.commonutil.exception.CancellationNotEnabledException;
import com.movieticket.booking.commonutil.exception.CancellationWindowClosedException;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.UnauthorizedBookingAccessException;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.invoice.service.InvoiceService;
import com.movieticket.booking.payment.entity.Payment;
import com.movieticket.booking.payment.service.PaymentService;
import com.movieticket.booking.seats.service.ShowSeatService;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.theaters.entity.Theater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingCancellationServiceImpl implements BookingCancellationService {

    private static final Logger log = LoggerFactory.getLogger(BookingCancellationServiceImpl.class);

    private final BookingDao bookingDao;
    private final BookingSeatDao bookingSeatDao;
    private final BookingProperties bookingProperties;
    private final PaymentService paymentService;
    private final ShowSeatService showSeatService;
    private final InvoiceService invoiceService;

    public BookingCancellationServiceImpl(BookingDao bookingDao, BookingSeatDao bookingSeatDao,
                                            BookingProperties bookingProperties,
                                            PaymentService paymentService, ShowSeatService showSeatService,
                                            InvoiceService invoiceService) {
        this.bookingDao = bookingDao;
        this.bookingSeatDao = bookingSeatDao;
        this.bookingProperties = bookingProperties;
        this.paymentService = paymentService;
        this.showSeatService = showSeatService;
        this.invoiceService = invoiceService;
    }

    @Override
    @Transactional
    public CancelBookingResponse cancelBooking(Long bookingId, String userReference) {
        log.debug("Cancellation requested bookingId={}", bookingId);
        Booking booking = bookingDao.findDetailedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id=" + bookingId));

        validateAccess(booking, userReference);
        validateCancellable(booking);

        Show show = booking.getShow();
        Theater theater = show.getTheater();
        if (!theater.isCancellationEnabled()) {
            throw new CancellationNotEnabledException(
                    "Cancellation is not enabled for theater id=" + theater.getId());
        }

        LocalDateTime cancellationDeadline = show.getStartTime()
                .minusHours(bookingProperties.getCancelMinHoursBeforeShow());
        if (LocalDateTime.now().isAfter(cancellationDeadline)) {
            throw new CancellationWindowClosedException(
                    "Cancellation is allowed only until "
                            + bookingProperties.getCancelMinHoursBeforeShow()
                            + " hours before show start");
        }

        Payment chargePayment = paymentService.findChargeByBookingId(bookingId);
        if (chargePayment.getStatus() != PaymentStatus.SUCCESS) {
            throw new BookingNotCancellableException("Booking payment is not eligible for refund");
        }
        if (paymentService.findRefundByBookingId(bookingId).isPresent()) {
            throw new BookingNotCancellableException("Booking has already been refunded");
        }

        Payment refundPayment = paymentService.createRefund(booking);
        List<Long> seatIds = bookingSeatDao.findByBooking_Id(booking.getId()).stream()
                .map(bookingSeat -> bookingSeat.getSeat().getId())
                .toList();
        if (seatIds.isEmpty()) {
            seatIds = List.of(booking.getSeat().getId());
        }
        showSeatService.cancelBookedSeats(show.getId(), seatIds, booking);
        booking.setStatus(BookingStatus.CANCELLED);
        bookingDao.save(booking);

        CancelBookingResponse response = new CancelBookingResponse();
        response.setBookingId(booking.getId());
        response.setStatus(booking.getStatus());
        InvoiceResponse refundInvoice = invoiceService.generateRefundInvoice(
                booking, chargePayment, refundPayment.getGatewayTxnId());
        response.setRefundAmount(refundInvoice.getTotalAmount());
        response.setRefundInvoice(refundInvoice);
        log.info("Booking cancelled bookingId={} showId={} refundAmount={} seatCount={}",
                booking.getId(), show.getId(), refundInvoice.getTotalAmount(), seatIds.size());
        return response;
    }

    private void validateAccess(Booking booking, String userReference) {
        if (userReference == null || userReference.isBlank()
                || !booking.getUserReference().equals(userReference)) {
            throw new UnauthorizedBookingAccessException("User is not authorized to cancel this booking");
        }
    }

    private void validateCancellable(Booking booking) {
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingNotCancellableException(
                    "Only confirmed bookings can be cancelled; current status=" + booking.getStatus());
        }
    }
}
