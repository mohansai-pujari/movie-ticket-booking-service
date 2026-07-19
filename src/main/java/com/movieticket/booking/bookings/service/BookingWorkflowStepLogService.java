package com.movieticket.booking.bookings.service;

import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;

public interface BookingWorkflowStepLogService {

    void logStep(String workflowId, Long bookingId, String stepName, BookingWorkflowStepStatus status, String payloadJson);
}
