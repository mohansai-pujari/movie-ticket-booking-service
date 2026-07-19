package com.movieticket.booking.catalog.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class CatalogDateRange {

    private CatalogDateRange() {
    }

    /**
     * When no date is selected, catalog browse defaults to today.
     */
    public static LocalDate resolveDate(LocalDate date) {
        return date != null ? date : LocalDate.now();
    }

    public static LocalDateTime startOfDay(LocalDate date) {
        return resolveDate(date).atStartOfDay();
    }

    public static LocalDateTime endOfDay(LocalDate date) {
        return resolveDate(date).atTime(LocalTime.of(23, 59, 59));
    }
}
