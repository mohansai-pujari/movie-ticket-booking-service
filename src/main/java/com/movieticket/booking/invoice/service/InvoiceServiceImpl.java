package com.movieticket.booking.invoice.service;

import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.bookings.service.BookingPricingMapper;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.exception.InvoiceNotAvailableException;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.UnauthorizedBookingAccessException;
import com.movieticket.booking.invoice.dao.InvoiceDao;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.invoice.entity.Invoice;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.payment.entity.Payment;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.pricing.util.RefundAmountCalculator;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.theaters.entity.Theater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceServiceImpl.class);

    private final InvoiceDao invoiceDao;
    private final InvoiceMapper invoiceMapper;

    public InvoiceServiceImpl(InvoiceDao invoiceDao, InvoiceMapper invoiceMapper) {
        this.invoiceDao = invoiceDao;
        this.invoiceMapper = invoiceMapper;
    }

    @Override
    @Transactional
    public InvoiceResponse generatePaymentInvoice(Booking booking, Payment payment) {
        return invoiceMapper.toResponse(persistInvoice(booking, payment, InvoiceType.PAYMENT, null));
    }

    @Override
    @Transactional
    public InvoiceResponse generateRefundInvoice(Booking booking, Payment chargePayment, String refundGatewayTxnId) {
        return invoiceMapper.toResponse(
                persistInvoice(booking, chargePayment, InvoiceType.REFUND, refundGatewayTxnId));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long bookingId, InvoiceType type, String userReference) {
        Invoice invoice = invoiceDao.findByBooking_IdAndType(bookingId, type)
                .orElseThrow(() -> new InvoiceNotAvailableException(
                        "Invoice not available for bookingId=" + bookingId + " type=" + type));
        validateAccess(invoice, userReference);
        return invoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoicesForBooking(Long bookingId, String userReference) {
        List<Invoice> invoices = invoiceDao.findByBooking_IdOrderByCreatedAtAsc(bookingId);
        if (invoices.isEmpty()) {
            throw new ResourceNotFoundException("No invoices found for bookingId=" + bookingId);
        }
        validateAccess(invoices.get(0), userReference);
        return invoices.stream().map(invoiceMapper::toResponse).toList();
    }

    private Invoice persistInvoice(Booking booking, Payment payment, InvoiceType type, String refundGatewayTxnId) {
        return invoiceDao.findByBooking_IdAndType(booking.getId(), type)
                .orElseGet(() -> {
                    Invoice saved = invoiceDao.save(buildInvoice(booking, payment, type, refundGatewayTxnId));
                    log.debug("Invoice generated bookingId={} type={} invoiceNumber={} totalAmount={}",
                            booking.getId(), type, saved.getInvoiceNumber(), saved.getTotalAmount());
                    return saved;
                });
    }

    private Invoice buildInvoice(Booking booking, Payment payment, InvoiceType type, String refundGatewayTxnId) {
        Show show = booking.getShow();
        Movie movie = show.getMovie();
        Theater theater = show.getTheater();
        Seat seat = booking.getSeat();
        BigDecimal refundableAmount = RefundAmountCalculator.calculateRefundableAmount(booking);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(buildInvoiceNumber(booking.getId(), type));
        invoice.setBooking(booking);
        invoice.setType(type);
        invoice.setUserReference(booking.getUserReference());
        invoice.setMovieTitle(movie.getTitle());
        invoice.setTheaterName(theater.getName());
        invoice.setTheaterLocation(theater.getLocation());
        invoice.setShowStartTime(show.getStartTime());
        invoice.setMovieDurationMinutes(movie.getDurationMinutes());
        invoice.setSeatLabel(seat.getRowLabel() + seat.getSeatNumber());
        invoice.setPricingTier(booking.getPricingTier());
        invoice.setBaseShowPrice(show.getPrice());
        invoice.setTicketPriceBeforeDiscount(booking.getTicketPriceBeforeDiscount());
        invoice.setTicketPriceAfterDiscount(booking.getTicketPriceAfterDiscount());
        invoice.setConvenienceFee(booking.getConvenienceFee());
        invoice.setGstOnTicket(booking.getGstOnTicket());
        invoice.setGstOnConvenienceFee(booking.getGstOnConvenienceFee());
        invoice.setDiscountAmount(booking.getDiscountAmount());
        invoice.setDiscountCode(booking.getDiscountCode());
        invoice.setWeekendSurgeApplied(booking.isWeekendSurgeApplied());
        if (type == InvoiceType.REFUND) {
            invoice.setRefundableAmount(refundableAmount);
            invoice.setTotalAmount(refundableAmount);
        } else {
            invoice.setTotalAmount(booking.getTotalPrice());
        }
        if (payment != null) {
            invoice.setPaymentGateway(payment.getGateway());
            invoice.setGatewayTxnId(payment.getGatewayTxnId());
        }
        invoice.setRefundGatewayTxnId(refundGatewayTxnId);
        return invoice;
    }

    private void validateAccess(Invoice invoice, String userReference) {
        if (!invoice.getUserReference().equals(userReference)) {
            throw new UnauthorizedBookingAccessException("User is not authorized to view this invoice");
        }
    }

    static String buildInvoiceNumber(Long bookingId, InvoiceType type) {
        return "INV-" + bookingId + "-" + type.name();
    }

    static PriceBreakdown pricingFromBooking(Booking booking) {
        return BookingPricingMapper.toPriceBreakdown(booking);
    }
}
