package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.invoice.service.InvoiceService;
import com.movieticket.booking.payment.entity.Payment;
import com.movieticket.booking.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingInvoiceGenerationServiceImpl implements BookingInvoiceGenerationService {

    private static final Logger log = LoggerFactory.getLogger(BookingInvoiceGenerationServiceImpl.class);

    private final BookingDao bookingDao;
    private final PaymentService paymentService;
    private final InvoiceService invoiceService;

    public BookingInvoiceGenerationServiceImpl(BookingDao bookingDao,
                                               PaymentService paymentService,
                                               InvoiceService invoiceService) {
        this.bookingDao = bookingDao;
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
    }

    @Override
    @Transactional
    public void generatePaymentInvoiceForBooking(Long bookingId) {
        Booking detailedBooking = bookingDao.findDetailedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id=" + bookingId));
        Payment payment = paymentService.findChargeByBookingId(detailedBooking.getId());
        invoiceService.generatePaymentInvoice(detailedBooking, payment);
        log.debug("Payment invoice generated bookingId={}", bookingId);
    }
}
