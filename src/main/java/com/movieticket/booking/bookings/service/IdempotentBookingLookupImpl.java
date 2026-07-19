package com.movieticket.booking.bookings.service;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dao.BookingSeatDao;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.bookings.service.IdempotentBookingLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class IdempotentBookingLookupImpl implements IdempotentBookingLookup {

    private static final Logger log = LoggerFactory.getLogger(IdempotentBookingLookupImpl.class);

    private final BookingDao bookingDao;
    private final BookingSeatDao bookingSeatDao;
    private final BookingMapper bookingMapper;

    public IdempotentBookingLookupImpl(BookingDao bookingDao, BookingSeatDao bookingSeatDao,
                                       BookingMapper bookingMapper) {
        this.bookingDao = bookingDao;
        this.bookingSeatDao = bookingSeatDao;
        this.bookingMapper = bookingMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingResponse> findExisting(BookingRequest request, String idempotencyKey) {
        return bookingDao.findDetailedByIdempotencyKey(idempotencyKey)
                .map(existing -> {
                    validateIdempotencyMatch(request, existing);
                    log.debug("Idempotency key matched existing booking bookingId={} status={}",
                            existing.getId(), existing.getStatus());
                    return bookingMapper.toResponse(existing);
                });
    }

    private void validateIdempotencyMatch(BookingRequest request, Booking existing) {
        List<Long> requestedSeatIds = request.resolveSeatIds();
        List<Long> existingSeatIds = bookingSeatDao.findByBooking_Id(existing.getId()).stream()
                .map(bookingSeat -> bookingSeat.getSeat().getId())
                .sorted()
                .toList();
        if (existingSeatIds.isEmpty()) {
            existingSeatIds = List.of(existing.getSeat().getId());
        }

        if (!existing.getUserReference().equals(request.getUserReference())
                || !existing.getShow().getId().equals(request.getShowId())
                || !existingSeatIds.equals(requestedSeatIds)
                || !normalizeDiscountCode(request.getDiscountCode())
                        .equals(normalizeDiscountCode(existing.getDiscountCode()))) {
            throw new ValidationException(
                    "Idempotency-Key was already used with different booking parameters");
        }
    }

    private String normalizeDiscountCode(String discountCode) {
        return discountCode == null ? "" : discountCode.trim().toUpperCase();
    }
}
