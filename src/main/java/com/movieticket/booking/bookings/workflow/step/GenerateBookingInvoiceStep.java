package com.movieticket.booking.bookings.workflow.step;

import com.movieticket.booking.bookings.service.BookingInvoiceGenerationService;
import com.movieticket.booking.bookings.service.BookingWorkflowStepLogService;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.bookings.workflow.BookingWorkflowStep;
import com.movieticket.booking.commonutil.constant.BookingWorkflowStepNames;
import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(5)
public class GenerateBookingInvoiceStep implements BookingWorkflowStep {

    private final BookingInvoiceGenerationService bookingInvoiceGenerationService;
    private final BookingWorkflowStepLogService workflowStepLogService;

    public GenerateBookingInvoiceStep(BookingInvoiceGenerationService bookingInvoiceGenerationService,
                                      BookingWorkflowStepLogService workflowStepLogService) {
        this.bookingInvoiceGenerationService = bookingInvoiceGenerationService;
        this.workflowStepLogService = workflowStepLogService;
    }

    @Override
    public String getName() {
        return BookingWorkflowStepNames.GENERATE_INVOICE;
    }

    @Override
    @Transactional
    public void execute(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.STARTED, null);

        bookingInvoiceGenerationService.generatePaymentInvoiceForBooking(context.getBooking().getId());

        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPLETED, null);
    }

    @Override
    public void compensate(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPENSATED, null);
    }
}
