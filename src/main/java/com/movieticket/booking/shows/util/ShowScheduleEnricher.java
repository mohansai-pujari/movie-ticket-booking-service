package com.movieticket.booking.shows.util;

import com.movieticket.booking.shows.dto.ShowResponse;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ShowScheduleEnricher {

    private ShowScheduleEnricher() {
    }

    public static void enrich(ShowResponse response, LocalDateTime startTime) {
        if (response == null || startTime == null) {
            return;
        }
        LocalDate showDate = startTime.toLocalDate();
        response.setShowDate(showDate);
        response.setDayOfWeek(formatDay(startTime.getDayOfWeek()));
    }

    private static String formatDay(DayOfWeek dayOfWeek) {
        return dayOfWeek.name();
    }
}
