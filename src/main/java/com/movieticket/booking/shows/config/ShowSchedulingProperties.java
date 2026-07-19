package com.movieticket.booking.shows.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.show")
public class ShowSchedulingProperties {

    /** Minutes blocked after show end (movie runtime + this buffer) before another show may start on the same screen. */
    private int turnaroundBufferMinutes = 10;

    public int getTurnaroundBufferMinutes() {
        return turnaroundBufferMinutes;
    }

    public void setTurnaroundBufferMinutes(int turnaroundBufferMinutes) {
        this.turnaroundBufferMinutes = turnaroundBufferMinutes;
    }
}
