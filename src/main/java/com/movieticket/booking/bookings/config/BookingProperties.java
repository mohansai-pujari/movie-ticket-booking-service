package com.movieticket.booking.bookings.config;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.booking")
public class BookingProperties {

    private int holdTtlMinutes = 5;
    private boolean mockPaymentFailureEnabled = true;
    private int cancelMinHoursBeforeShow = 4;

    public int getHoldTtlMinutes() {
        return holdTtlMinutes;
    }

    public void setHoldTtlMinutes(int holdTtlMinutes) {
        this.holdTtlMinutes = holdTtlMinutes;
    }

    public boolean isMockPaymentFailureEnabled() {
        return mockPaymentFailureEnabled;
    }

    public void setMockPaymentFailureEnabled(boolean mockPaymentFailureEnabled) {
        this.mockPaymentFailureEnabled = mockPaymentFailureEnabled;
    }

    public int getCancelMinHoursBeforeShow() {
        return cancelMinHoursBeforeShow;
    }

    public void setCancelMinHoursBeforeShow(int cancelMinHoursBeforeShow) {
        this.cancelMinHoursBeforeShow = cancelMinHoursBeforeShow;
    }
}
