package com.movieticket.booking.catalog.dto;

import java.time.LocalDate;

public record MovieShowtimeCriteria(
        String city,
        LocalDate date,
        Long theaterId,
        Long screenId
) {
}
