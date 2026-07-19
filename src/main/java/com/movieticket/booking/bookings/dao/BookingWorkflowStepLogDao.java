package com.movieticket.booking.bookings.dao;

import com.movieticket.booking.bookings.entity.BookingWorkflowStepLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingWorkflowStepLogDao extends JpaRepository<BookingWorkflowStepLog, Long> {
}
