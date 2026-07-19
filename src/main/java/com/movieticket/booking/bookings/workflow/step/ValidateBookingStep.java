package com.movieticket.booking.bookings.workflow.step;

import com.movieticket.booking.bookings.service.BookingWorkflowStepLogService;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.bookings.workflow.BookingWorkflowStep;
import com.movieticket.booking.commonutil.constant.BookingWorkflowStepNames;
import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;
import com.movieticket.booking.commonutil.exception.InvalidSeatForShowException;
import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.ShowAlreadyStartedException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.pricing.service.PricingService;
import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.dao.ShowDao;
import com.movieticket.booking.shows.entity.Show;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
public class ValidateBookingStep implements BookingWorkflowStep {

    private static final Logger log = LoggerFactory.getLogger(ValidateBookingStep.class);

    private final ShowDao showDao;
    private final SeatDao seatDao;
    private final PricingService pricingService;
    private final BookingWorkflowStepLogService workflowStepLogService;

    public ValidateBookingStep(ShowDao showDao, SeatDao seatDao, PricingService pricingService,
                               BookingWorkflowStepLogService workflowStepLogService) {
        this.showDao = showDao;
        this.seatDao = seatDao;
        this.pricingService = pricingService;
        this.workflowStepLogService = workflowStepLogService;
    }

    @Override
    public String getName() {
        return BookingWorkflowStepNames.VALIDATE_BOOKING;
    }

    @Override
    @Transactional
    public void execute(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), null, getName(),
                BookingWorkflowStepStatus.STARTED, null);

        List<Long> seatIds = context.getRequest().resolveSeatIds();
        if (seatIds.isEmpty()) {
            throw new ValidationException("At least one seatId or seatIds entry is required");
        }

        Long showId = context.getRequest().getShowId();
        Show show = showDao.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id=" + showId));

        if (!show.getStartTime().isAfter(LocalDateTime.now())) {
            throw new ShowAlreadyStartedException("Show already started for showId=" + showId);
        }

        List<Seat> seats = new ArrayList<>();
        for (Long seatId : seatIds) {
            Seat seat = seatDao.findById(seatId)
                    .orElseThrow(() -> new ResourceNotFoundException("Seat not found with id=" + seatId));
            if (!seat.getScreen().getId().equals(show.getScreen().getId())) {
                throw new InvalidSeatForShowException("Seat does not belong to show screen for showId=" + showId);
            }
            if (!seat.getTheater().getId().equals(show.getTheater().getId())) {
                throw new InvalidSeatForShowException("Seat does not belong to show theater for showId=" + showId);
            }
            seats.add(seat);
        }

        context.setShow(show);
        context.setSeats(seats);
        context.setSeat(seats.get(0));
        PriceBreakdown priceBreakdown = pricingService.calculatePrice(
                show, seats, context.getRequest().getDiscountCode());
        context.setPriceBreakdown(priceBreakdown);
        context.setTotalPrice(priceBreakdown.getTotalPrice());

        log.debug("Booking validation passed workflowId={} showId={} seatCount={} totalPrice={}",
                context.getWorkflowId(), showId, seats.size(), priceBreakdown.getTotalPrice());

        workflowStepLogService.logStep(context.getWorkflowId(), null, getName(),
                BookingWorkflowStepStatus.COMPLETED, null);
    }

    @Override
    public void compensate(BookingWorkflowContext context) {
        workflowStepLogService.logStep(context.getWorkflowId(), context.getBookingId(), getName(),
                BookingWorkflowStepStatus.COMPENSATED, null);
    }
}
