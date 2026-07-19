package com.movieticket.booking.payment.service;

import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.payment.dto.PaymentResponse;
import com.movieticket.booking.payment.entity.Payment;
import com.movieticket.booking.payment.gateway.PaymentResult;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentService {

    PaymentResult processPayment(BookingRequest request, BigDecimal amount, String bookingReference);

    Payment savePayment(Booking booking, PaymentResult result);

    Payment createRefund(Booking booking);

    void refundPayment(Booking booking);

    Payment findChargeByBookingId(Long bookingId);

    Optional<Payment> findRefundByBookingId(Long bookingId);

    Payment findByBookingId(Long bookingId);

    PaymentResponse getPaymentDetails(Long bookingId, PaymentType type);
}
