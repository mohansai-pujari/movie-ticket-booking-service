package com.movieticket.booking.catalog.dto;

import java.time.LocalDate;

public record MovieSearchCriteria(
        String city,
        LocalDate date,
        String genre,
        String title,
        Long theaterId,
        Boolean upcoming
) {
}
