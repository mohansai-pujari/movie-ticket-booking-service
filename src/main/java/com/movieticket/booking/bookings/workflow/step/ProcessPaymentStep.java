package com.movieticket.booking.bookings.workflow.step;

import com.movieticket.booking.bookings.service.BookingWorkflowStepLogService;
import com.movieticket.booking.bookings.service.BookingWorkflowTransactionService;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.bookings.workflow.BookingWorkflowStep;
import com.movieticket.booking.commonutil.constant.BookingWorkflowStepNames;
import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import com.movieticket.booking.commonutil.exception.PaymentFailedException;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class ProcessPaymentStep implements BookingWorkflowStep {

    private static final Logger log = LoggerFactory.getLogger(ProcessPaymentStep.class);

    private final PaymentService paymentService;
    private final BookingWorkflowTransactionService bookingWorkflowTransactionService;
    private final BookingWorkflowStepLogService workflowStepLogService;

    public ProcessPaymentStep(PaymentService paymentService,
                              BookingWorkflowTransactionService bookingWorkflowTransactionService,
                              BookingWorkflowStepLogService workflowStepLogService) {
        this.paymentService = paymentService;
        this.bookingWorkflowTransactionService = bookingWorkflowTransactionService;
        this.workflowStepLogService = workflowStepLogService;
    }

    @Override
    public String getName() {
        return BookingWorkflowStepNames.PROCESS_PAYMENT;
    }

    @Override
    public void execute(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.STARTED, null);

        bookingWorkflowTransactionService.markPaymentPending(
                context.getBooking(),
                context.getRequest().getShowId(),
                context.getSeatIds());

        PaymentResult result = paymentService.processPayment(
                context.getRequest(),
                context.getTotalPrice(),
                String.valueOf(context.getBookingId()));
        context.setPaymentResult(result);

        if (result.status() == PaymentStatus.FAILED) {
            bookingWorkflowTransactionService.recordPaymentFailure(context.getBooking(), result);
            throw new PaymentFailedException(result.failureMessage() != null
                    ? result.failureMessage()
                    : "Payment failed");
        }

        bookingWorkflowTransactionService.recordPaymentSuccess(context.getBooking(), result);
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPLETED, null);
    }

    @Override
    public void compensate(BookingWorkflowContext context) {
        if (context.getPaymentResult() != null && context.getPaymentResult().status() == PaymentStatus.SUCCESS) {
            log.debug("Compensating successful payment with refund bookingId={}", context.getBookingId());
            paymentService.refundPayment(context.getBooking());
        }
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPENSATED, null);
    }
}
