package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dao.BookingWorkflowStepLogDao;
import com.movieticket.booking.bookings.entity.BookingWorkflowStepLog;
import com.movieticket.booking.commonutil.enums.BookingWorkflowStepStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingWorkflowStepLogServiceImpl implements BookingWorkflowStepLogService {

    private final BookingWorkflowStepLogDao bookingWorkflowStepLogDao;
    private final BookingDao bookingDao;

    public BookingWorkflowStepLogServiceImpl(BookingWorkflowStepLogDao bookingWorkflowStepLogDao,
                                             BookingDao bookingDao) {
        this.bookingWorkflowStepLogDao = bookingWorkflowStepLogDao;
        this.bookingDao = bookingDao;
    }

    @Override
    @Transactional
    public void logStep(String workflowId, Long bookingId, String stepName,
                        BookingWorkflowStepStatus status, String payloadJson) {
        BookingWorkflowStepLog logEntry = new BookingWorkflowStepLog();
        if (bookingId != null) {
            logEntry.setBooking(bookingDao.getReferenceById(bookingId));
        }
        logEntry.setWorkflowId(workflowId);
        logEntry.setStepName(stepName);
        logEntry.setStatus(status);
        logEntry.setPayloadJson(payloadJson);
        bookingWorkflowStepLogDao.save(logEntry);
    }
}
