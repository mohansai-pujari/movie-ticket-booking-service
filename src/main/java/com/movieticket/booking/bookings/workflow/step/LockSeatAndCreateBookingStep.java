package com.movieticket.booking.bookings.workflow.step;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.service.BookingWorkflowStepLogService;
import com.movieticket.booking.bookings.service.BookingWorkflowTransactionService;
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
@Order(2)
public class LockSeatAndCreateBookingStep implements BookingWorkflowStep {

    private final BookingWorkflowTransactionService bookingWorkflowTransactionService;
    private final BookingDao bookingDao;
    private final ShowSeatService showSeatService;
    private final BookingWorkflowStepLogService workflowStepLogService;

    public LockSeatAndCreateBookingStep(BookingWorkflowTransactionService bookingWorkflowTransactionService,
                                        BookingDao bookingDao, ShowSeatService showSeatService,
                                        BookingWorkflowStepLogService workflowStepLogService) {
        this.bookingWorkflowTransactionService = bookingWorkflowTransactionService;
        this.bookingDao = bookingDao;
        this.showSeatService = showSeatService;
        this.workflowStepLogService = workflowStepLogService;
    }

    @Override
    public String getName() {
        return BookingWorkflowStepNames.LOCK_SEAT_AND_CREATE_BOOKING;
    }

    @Override
    public void execute(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), null, getName(),
                BookingWorkflowStepStatus.STARTED, null);
        bookingWorkflowTransactionService.lockSeatAndCreateBooking(context);
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPLETED, null);
    }

    @Override
    @Transactional
    public void compensate(BookingWorkflowContext context) {
        if (context.getBooking() != null && context.getBooking().getId() != null) {
            bookingDao.findById(context.getBooking().getId()).ifPresent(booking -> {
                if (booking.getStatus() != BookingStatus.PAYMENT_FAILED
                        && booking.getStatus() != BookingStatus.CONFIRMED) {
                    booking.setStatus(BookingStatus.CANCELLED);
                    bookingDao.save(booking);
                }
            });
        }
        showSeatService.releaseSeats(context.getRequest().getShowId(), context.getSeatIds());
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPENSATED, null);
    }
}
