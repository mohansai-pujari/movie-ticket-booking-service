package com.movieticket.booking.bookings.facade;

import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.service.BookingMapper;
import com.movieticket.booking.bookings.workflow.BookingWorkflowContext;
import com.movieticket.booking.bookings.workflow.BookingWorkflowRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class BookingFacade {

    private static final Logger log = LoggerFactory.getLogger(BookingFacade.class);

    private final BookingWorkflowRunner bookingWorkflowRunner;
    private final BookingMapper bookingMapper;

    public BookingFacade(BookingWorkflowRunner bookingWorkflowRunner, BookingMapper bookingMapper) {
        this.bookingWorkflowRunner = bookingWorkflowRunner;
        this.bookingMapper = bookingMapper;
    }

    public BookingResponse createBooking(BookingRequest request, String idempotencyKey) {
        BookingWorkflowContext context = new BookingWorkflowContext(
                request, idempotencyKey, UUID.randomUUID().toString());
        log.debug("Starting booking workflow workflowId={} showId={} seatCount={} gateway={}",
                context.getWorkflowId(), request.getShowId(), request.resolveSeatIds().size(),
                request.getPaymentGateway());
        bookingWorkflowRunner.execute(context);
        log.info("Booking workflow completed workflowId={} bookingId={} status={}",
                context.getWorkflowId(), context.getBooking().getId(), context.getBooking().getStatus());
        return bookingMapper.toResponse(context.getBooking(), context.getPaymentResult());
    }
}
