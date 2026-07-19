package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.facade.BookingFacade;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.bookings.dto.UserBookingsResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.SeatUnavailableException;
import com.movieticket.booking.bookings.service.BookingCancellationService;
import com.movieticket.booking.bookings.service.BookingService;
import com.movieticket.booking.bookings.service.IdempotentBookingLookup;
import com.movieticket.booking.invoice.service.InvoiceService;
import com.movieticket.booking.bookings.service.UserBookingQueryService;
import com.movieticket.booking.payment.dto.PaymentResponse;
import com.movieticket.booking.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
public class BookingServiceImpl implements BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingServiceImpl.class);

    private final BookingFacade bookingFacade;
    private final IdempotentBookingLookup idempotentBookingLookup;
    private final BookingDao bookingDao;
    private final BookingMapper bookingMapper;
    private final BookingCancellationService bookingCancellationService;
    private final InvoiceService invoiceService;
    private final UserBookingQueryService userBookingQueryService;
    private final PaymentService paymentService;

    public BookingServiceImpl(BookingFacade bookingFacade, IdempotentBookingLookup idempotentBookingLookup,
                              BookingDao bookingDao, BookingMapper bookingMapper,
                              BookingCancellationService bookingCancellationService,
                              InvoiceService invoiceService,
                              UserBookingQueryService userBookingQueryService,
                              PaymentService paymentService) {
        this.bookingFacade = bookingFacade;
        this.idempotentBookingLookup = idempotentBookingLookup;
        this.bookingDao = bookingDao;
        this.bookingMapper = bookingMapper;
        this.bookingCancellationService = bookingCancellationService;
        this.invoiceService = invoiceService;
        this.userBookingQueryService = userBookingQueryService;
        this.paymentService = paymentService;
    }

    @Override
    public BookingResponse createBooking(BookingRequest request, String idempotencyKey) {
        if (StringUtils.hasText(idempotencyKey)) {
            Optional<BookingResponse> existing = idempotentBookingLookup.findExisting(request, idempotencyKey);
            if (existing.isPresent()) {
                log.debug("Idempotent booking replay returned existing booking bookingId={} showId={}",
                        existing.get().getBookingId(), request.getShowId());
                return existing.get();
            }
        }
        try {
            return bookingFacade.createBooking(request, idempotencyKey);
        } catch (SeatUnavailableException ex) {
            if (StringUtils.hasText(idempotencyKey)) {
                return idempotentBookingLookup.findExisting(request, idempotencyKey).orElseThrow(() -> ex);
            }
            throw ex;
        } catch (DataIntegrityViolationException ex) {
            if (StringUtils.hasText(idempotencyKey)) {
                Optional<BookingResponse> replay = idempotentBookingLookup.findExisting(request, idempotencyKey);
                if (replay.isPresent()) {
                    return replay.get();
                }
            }
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id) {
        Booking booking = bookingDao.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id=" + id));
        return bookingMapper.toResponse(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long bookingId, PaymentType type) {
        if (!bookingDao.existsById(bookingId)) {
            throw new ResourceNotFoundException("Booking not found with id=" + bookingId);
        }
        return paymentService.getPaymentDetails(bookingId, type);
    }

    @Override
    public CancelBookingResponse cancelBooking(Long bookingId, String userReference) {
        return bookingCancellationService.cancelBooking(bookingId, userReference);
    }

    @Override
    public InvoiceResponse getInvoice(Long bookingId, InvoiceType type, String userReference) {
        return invoiceService.getInvoice(bookingId, type, userReference);
    }

    @Override
    public List<InvoiceResponse> listInvoices(Long bookingId, String userReference) {
        return invoiceService.listInvoicesForBooking(bookingId, userReference);
    }

    @Override
    public UserBookingsResponse listUserBookings(String userReference, String eventFilter) {
        return userBookingQueryService.listBookingsForUser(userReference, eventFilter);
    }
}
