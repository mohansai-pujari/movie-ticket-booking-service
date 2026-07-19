package com.movieticket.booking.commonutil.enums;

public enum SeatType {
    REGULAR,
    GOLD,
    PLATINUM;

    public boolean isSurgeEligible() {
        return this == GOLD || this == PLATINUM;
    }
}
