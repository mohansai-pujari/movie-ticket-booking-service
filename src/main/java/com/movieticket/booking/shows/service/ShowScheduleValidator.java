package com.movieticket.booking.shows.service;

import com.movieticket.booking.commonutil.exception.ShowScheduleConflictException;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.shows.config.ShowSchedulingProperties;
import com.movieticket.booking.shows.dao.ShowDao;
import com.movieticket.booking.shows.entity.Show;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class ShowScheduleValidator {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int MAX_LOOKBACK_HOURS = 6;

    private final ShowDao showDao;
    private final ShowSchedulingProperties showSchedulingProperties;

    public ShowScheduleValidator(ShowDao showDao, ShowSchedulingProperties showSchedulingProperties) {
        this.showDao = showDao;
        this.showSchedulingProperties = showSchedulingProperties;
    }

    public void assertScreenAvailable(Long screenId, Movie movie, LocalDateTime startTime, Long excludeShowId) {
        int bufferMinutes = showSchedulingProperties.getTurnaroundBufferMinutes();
        LocalDateTime candidateEnd = blockedWindowEnd(startTime, movie.getDurationMinutes(), bufferMinutes);
        LocalDateTime searchFrom = startTime.minusHours(MAX_LOOKBACK_HOURS);

        List<Show> candidates = showDao.findScheduleCandidates(
                screenId, searchFrom, candidateEnd, excludeShowId);

        for (Show existing : candidates) {
            LocalDateTime existingEnd = blockedWindowEnd(
                    existing.getStartTime(),
                    existing.getMovie().getDurationMinutes(),
                    bufferMinutes);
            if (overlaps(startTime, candidateEnd, existing.getStartTime(), existingEnd)) {
                throw new ShowScheduleConflictException(
                        "Screen id=" + screenId + " is not available: conflicts with show id=" + existing.getId()
                                + " (blocked window " + existing.getStartTime().format(TIME_FORMAT)
                                + " to " + existingEnd.format(TIME_FORMAT)
                                + ", includes " + bufferMinutes + " min turnaround buffer)");
            }
        }
    }

    LocalDateTime blockedWindowEnd(LocalDateTime startTime, int durationMinutes, int bufferMinutes) {
        return startTime.plusMinutes(durationMinutes).plusMinutes(bufferMinutes);
    }

    private boolean overlaps(LocalDateTime startA, LocalDateTime endA,
                             LocalDateTime startB, LocalDateTime endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }
}
