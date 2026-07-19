package com.movieticket.booking.bookings.workflow;

public interface BookingWorkflowStep {

    String getName();

    void execute(BookingWorkflowContext context);

    void compensate(BookingWorkflowContext context);
}
