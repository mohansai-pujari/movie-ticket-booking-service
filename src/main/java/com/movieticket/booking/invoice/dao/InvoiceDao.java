package com.movieticket.booking.invoice.dao;
import com.movieticket.booking.invoice.entity.Invoice;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceDao extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByBooking_IdAndType(Long bookingId, InvoiceType type);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByBooking_IdOrderByCreatedAtAsc(Long bookingId);
}
