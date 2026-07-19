package com.movieticket.booking.bookings.service;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.bookings.dao.BookingSeatDao;
import com.movieticket.booking.payment.dao.PaymentDao;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.BookingTicketResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.payment.entity.Payment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookingMapper {

    private final PaymentDao paymentDao;
    private final BookingTicketMapper bookingTicketMapper;

    public BookingMapper(PaymentDao paymentDao, BookingTicketMapper bookingTicketMapper) {
        this.paymentDao = paymentDao;
        this.bookingTicketMapper = bookingTicketMapper;
    }

    public BookingResponse toResponse(Booking booking) {
        List<BookingTicketResponse> tickets = bookingTicketMapper.resolveTickets(booking);

        BookingResponse response = new BookingResponse();
        response.setBookingId(booking.getId());
        response.setStatus(booking.getStatus());
        response.setShowId(booking.getShow().getId());
        response.setSeatId(booking.getSeat().getId());
        response.setTickets(tickets);
        response.setSeatIds(tickets.stream().map(BookingTicketResponse::getSeatId).toList());
        response.setTicketCount(booking.getTicketCount());
        response.setTotalPrice(booking.getTotalPrice());
        response.setPricing(BookingPricingMapper.toPriceBreakdown(booking));

        paymentDao.findByBooking_IdAndType(booking.getId(), PaymentType.CHARGE)
                .ifPresent(payment -> response.setPayment(toPaymentInfo(payment)));
        return response;
    }

    public BookingResponse toResponse(Booking booking, PaymentResult paymentResult) {
        BookingResponse response = toResponse(booking);
        if (paymentResult != null) {
            BookingResponse.PaymentInfo info = new BookingResponse.PaymentInfo();
            info.setGateway(paymentResult.gateway());
            info.setStatus(paymentResult.status());
            info.setGatewayTxnId(paymentResult.gatewayTxnId());
            info.setFailureCode(paymentResult.failureCode());
            info.setFailureMessage(paymentResult.failureMessage());
            response.setPayment(info);
        }
        return response;
    }

    private BookingResponse.PaymentInfo toPaymentInfo(Payment payment) {
        BookingResponse.PaymentInfo info = new BookingResponse.PaymentInfo();
        info.setGateway(payment.getGateway());
        info.setStatus(payment.getStatus());
        info.setGatewayTxnId(payment.getGatewayTxnId());
        info.setFailureCode(payment.getFailureCode());
        info.setFailureMessage(payment.getFailureMessage());
        return info;
    }
}
