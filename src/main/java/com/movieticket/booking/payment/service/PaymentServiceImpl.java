package com.movieticket.booking.payment.service;

import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.payment.dao.PaymentDao;
import com.movieticket.booking.payment.dto.PaymentResponse;
import com.movieticket.booking.payment.entity.Payment;
import com.movieticket.booking.payment.gateway.MockPaymentScenarioResolver;
import com.movieticket.booking.payment.gateway.PaymentGatewayFactory;
import com.movieticket.booking.payment.gateway.PaymentRequest;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.pricing.util.RefundAmountCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentGatewayFactory paymentGatewayFactory;
    private final MockPaymentScenarioResolver scenarioResolver;
    private final PaymentDao paymentDao;
    private final PaymentMapper paymentMapper;

    public PaymentServiceImpl(PaymentGatewayFactory paymentGatewayFactory,
                              MockPaymentScenarioResolver scenarioResolver,
                              PaymentDao paymentDao,
                              PaymentMapper paymentMapper) {
        this.paymentGatewayFactory = paymentGatewayFactory;
        this.scenarioResolver = scenarioResolver;
        this.paymentDao = paymentDao;
        this.paymentMapper = paymentMapper;
    }

    @Override
    public PaymentResult processPayment(BookingRequest request, BigDecimal amount, String bookingReference) {
        PaymentFailureScenario scenario = request.getSimulateFailure() != null
                ? request.getSimulateFailure()
                : PaymentFailureScenario.NONE;
        PaymentRequest paymentRequest = new PaymentRequest(
                request.getPaymentGateway(), amount, bookingReference, scenario);

        PaymentResult simulated = scenarioResolver.resolve(paymentRequest);
        if (simulated != null) {
            log.warn("Mock payment failed gateway={} code={}", simulated.gateway(), simulated.failureCode());
            return simulated;
        }

        PaymentResult result = paymentGatewayFactory.getStrategy(request.getPaymentGateway()).process(paymentRequest);
        log.debug("Payment processed gateway={} status={}", result.gateway(), result.status());
        return result;
    }

    @Override
    @Transactional
    public Payment savePayment(Booking booking, PaymentResult result) {
        Payment payment = paymentDao.findByBooking_IdAndType(booking.getId(), PaymentType.CHARGE)
                .orElseGet(Payment::new);
        payment.setBooking(booking);
        payment.setType(PaymentType.CHARGE);
        payment.setGateway(result.gateway());
        payment.setStatus(result.status());
        payment.setAmount(booking.getTotalPrice());
        payment.setGatewayTxnId(result.gatewayTxnId());
        payment.setFailureCode(result.failureCode());
        payment.setFailureMessage(result.failureMessage());
        Payment saved = paymentDao.save(payment);
        log.debug("Payment record saved bookingId={} type={} status={} gateway={}",
                booking.getId(), saved.getType(), saved.getStatus(), saved.getGateway());
        return saved;
    }

    @Override
    @Transactional
    public Payment createRefund(Booking booking) {
        return paymentDao.findByBooking_IdAndType(booking.getId(), PaymentType.REFUND)
                .orElseGet(() -> {
                    Payment chargePayment = findChargeByBookingId(booking.getId());
                    String refundTxnId = "refund_" + chargePayment.getGateway().name().toLowerCase()
                            + "_mock_" + booking.getId();

                    Payment refund = new Payment();
                    refund.setBooking(booking);
                    refund.setType(PaymentType.REFUND);
                    refund.setOriginalPayment(chargePayment);
                    refund.setGateway(chargePayment.getGateway());
                    refund.setStatus(PaymentStatus.SUCCESS);
                    refund.setAmount(RefundAmountCalculator.calculateRefundableAmount(booking));
                    refund.setGatewayTxnId(refundTxnId);
                    Payment saved = paymentDao.save(refund);
                    log.info("Mock refund record created bookingId={} chargePaymentId={} refundTxnId={}",
                            booking.getId(), chargePayment.getId(), refundTxnId);
                    return saved;
                });
    }

    @Override
    @Transactional
    public void refundPayment(Booking booking) {
        createRefund(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public Payment findChargeByBookingId(Long bookingId) {
        return paymentDao.findByBooking_IdAndType(bookingId, PaymentType.CHARGE)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for bookingId=" + bookingId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findRefundByBookingId(Long bookingId) {
        return paymentDao.findByBooking_IdAndType(bookingId, PaymentType.REFUND);
    }

    @Override
    @Transactional(readOnly = true)
    public Payment findByBookingId(Long bookingId) {
        return findChargeByBookingId(bookingId);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentDetails(Long bookingId, PaymentType type) {
        Payment payment = paymentDao.findByBooking_IdAndType(bookingId, type)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for bookingId=" + bookingId + " type=" + type));
        return paymentMapper.toResponse(payment);
    }
}
