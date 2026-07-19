package com.movieticket.booking.catalog;

import com.movieticket.booking.catalog.util.CatalogDateRange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogDateRangeTest {

    @Test
    @DisplayName("resolveDate returns today when date is null")
    void resolveDateDefaultsToToday() {
        assertThat(CatalogDateRange.resolveDate(null)).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("resolveDate preserves explicit date")
    void resolveDatePreservesExplicitDate() {
        LocalDate explicit = LocalDate.of(2026, 8, 15);
        assertThat(CatalogDateRange.resolveDate(explicit)).isEqualTo(explicit);
    }

    @Test
    @DisplayName("startOfDay and endOfDay default to today when date is null")
    void dayRangeDefaultsToToday() {
        LocalDate today = LocalDate.now();

        assertThat(CatalogDateRange.startOfDay(null)).isEqualTo(today.atStartOfDay());
        assertThat(CatalogDateRange.endOfDay(null)).isEqualTo(today.atTime(LocalTime.of(23, 59, 59)));
    }

    @Test
    @DisplayName("startOfDay and endOfDay use explicit date")
    void dayRangeUsesExplicitDate() {
        LocalDate date = LocalDate.of(2026, 7, 20);

        assertThat(CatalogDateRange.startOfDay(date)).isEqualTo(LocalDateTime.of(2026, 7, 20, 0, 0));
        assertThat(CatalogDateRange.endOfDay(date)).isEqualTo(LocalDateTime.of(2026, 7, 20, 23, 59, 59));
    }
}
