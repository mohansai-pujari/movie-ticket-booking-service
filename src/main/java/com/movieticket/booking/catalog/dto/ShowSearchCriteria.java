package com.movieticket.booking.catalog.dto;

import java.time.LocalDate;

public record ShowSearchCriteria(
        String city,
        Long movieId,
        Long theaterId,
        Long screenId,
        LocalDate date,
        Boolean upcoming,
        String genre,
        String title
) {
}
