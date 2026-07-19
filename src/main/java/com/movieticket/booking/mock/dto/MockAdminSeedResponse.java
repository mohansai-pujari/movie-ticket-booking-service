package com.movieticket.booking.mock.dto;

import java.util.List;
import java.util.Map;

public class MockAdminSeedResponse {

    private String status;
    private int moviesCreated;
    private int theatersCreated;
    private int screensSeeded;
    private int showsCreated;
    private int discountCodesCreated;
    private List<String> cities;
    private Map<String, Long> theaterKeys;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getMoviesCreated() {
        return moviesCreated;
    }

    public void setMoviesCreated(int moviesCreated) {
        this.moviesCreated = moviesCreated;
    }

    public int getTheatersCreated() {
        return theatersCreated;
    }

    public void setTheatersCreated(int theatersCreated) {
        this.theatersCreated = theatersCreated;
    }

    public int getScreensSeeded() {
        return screensSeeded;
    }

    public void setScreensSeeded(int screensSeeded) {
        this.screensSeeded = screensSeeded;
    }

    public int getShowsCreated() {
        return showsCreated;
    }

    public void setShowsCreated(int showsCreated) {
        this.showsCreated = showsCreated;
    }

    public int getDiscountCodesCreated() {
        return discountCodesCreated;
    }

    public void setDiscountCodesCreated(int discountCodesCreated) {
        this.discountCodesCreated = discountCodesCreated;
    }

    public List<String> getCities() {
        return cities;
    }

    public void setCities(List<String> cities) {
        this.cities = cities;
    }

    public Map<String, Long> getTheaterKeys() {
        return theaterKeys;
    }

    public void setTheaterKeys(Map<String, Long> theaterKeys) {
        this.theaterKeys = theaterKeys;
    }
}
