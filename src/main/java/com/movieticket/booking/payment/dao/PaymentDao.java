package com.movieticket.booking.payment.dao;

import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentDao extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBooking_IdAndType(Long bookingId, PaymentType type);
}
