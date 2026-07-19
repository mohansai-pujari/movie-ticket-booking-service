package com.movieticket.booking.bookings.workflow.step;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.service.BookingConfirmationService;
import com.movieticket.booking.bookings.service.BookingWorkflowStepLogService;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.bookings.workflow.BookingWorkflowStep;
import com.movieticket.booking.commonutil.constant.BookingWorkflowStepNames;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(4)
public class ConfirmBookingStep implements BookingWorkflowStep {

    private final BookingDao bookingDao;
    private final BookingConfirmationService bookingConfirmationService;
    private final ShowSeatService showSeatService;
    private final BookingWorkflowStepLogService workflowStepLogService;

    public ConfirmBookingStep(BookingDao bookingDao,
                              BookingConfirmationService bookingConfirmationService,
                              ShowSeatService showSeatService,
                              BookingWorkflowStepLogService workflowStepLogService) {
        this.bookingDao = bookingDao;
        this.bookingConfirmationService = bookingConfirmationService;
        this.showSeatService = showSeatService;
        this.workflowStepLogService = workflowStepLogService;
    }

    @Override
    public String getName() {
        return BookingWorkflowStepNames.CONFIRM_BOOKING;
    }

    @Override
    @Transactional
    public void execute(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.STARTED, null);

        bookingConfirmationService.confirmBooking(
                context.getBooking(),
                context.getRequest().getShowId(),
                context.getSeatIds());

        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPLETED, null);
    }

    @Override
    @Transactional
    public void compensate(BookingWorkflowContext context) {
        if (context.getBooking() != null && context.getBooking().getId() != null) {
            if (context.getBooking().getStatus() != BookingStatus.PAYMENT_FAILED) {
                context.getBooking().setStatus(BookingStatus.FAILED);
                bookingDao.save(context.getBooking());
            }
        }
        showSeatService.releaseSeats(context.getRequest().getShowId(), context.getSeatIds());
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPENSATED, null);
    }
}
