package com.movieticket.booking.payment.service;

import com.movieticket.booking.payment.dto.PaymentResponse;
import com.movieticket.booking.payment.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponse toResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.setPaymentId(payment.getId());
        response.setBookingId(payment.getBooking().getId());
        response.setType(payment.getType());
        response.setGateway(payment.getGateway());
        response.setStatus(payment.getStatus());
        response.setAmount(payment.getAmount());
        response.setGatewayTxnId(payment.getGatewayTxnId());
        response.setFailureCode(payment.getFailureCode());
        response.setFailureMessage(payment.getFailureMessage());
        if (payment.getOriginalPayment() != null) {
            response.setOriginalPaymentId(payment.getOriginalPayment().getId());
        }
        response.setProcessedAt(payment.getCreatedAt());
        response.setUpdatedAt(payment.getUpdatedAt());
        return response;
    }
}
