package com.movieticket.booking.seats.service;

import com.movieticket.booking.seats.dto.BulkSeatCreateRequest;
import com.movieticket.booking.seats.dto.BulkSeatCreateResponse;

public interface SeatBulkService {

    BulkSeatCreateResponse createSeatsBulk(Long theaterId, Long screenId, BulkSeatCreateRequest request);
}
