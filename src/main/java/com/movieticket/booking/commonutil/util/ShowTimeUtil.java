package com.movieticket.booking.commonutil.util;

import java.time.LocalDateTime;

public final class ShowTimeUtil {

    private ShowTimeUtil() {
    }

    public static LocalDateTime showEndTime(LocalDateTime startTime, int durationMinutes) {
        return startTime.plusMinutes(durationMinutes);
    }
}
