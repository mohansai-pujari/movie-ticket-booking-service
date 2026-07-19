package com.movieticket.booking.config;

import com.movieticket.booking.seats.service.ShowSeatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryScheduler.class);

    private final ShowSeatService showSeatService;

    public HoldExpiryScheduler(ShowSeatService showSeatService) {
        this.showSeatService = showSeatService;
    }

    @Scheduled(fixedDelayString = "${app.booking.hold-sweep-interval-ms:30000}")
    public void releaseExpiredHolds() {
        int released = showSeatService.releaseExpiredHolds();
        if (released > 0) {
            log.info("Released {} expired seat holds", released);
        }
    }
}
