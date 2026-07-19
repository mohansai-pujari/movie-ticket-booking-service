package com.movieticket.booking.theaters.dto;

import com.movieticket.booking.shows.dto.ShowResponse;

import java.time.LocalDate;
import java.util.List;

public class TheaterScheduleResponse {

    private Long theaterId;
    private String city;
    private LocalDate date;
    private List<ScreenScheduleResponse> screens;

    public Long getTheaterId() {
        return theaterId;
    }

    public void setTheaterId(Long theaterId) {
        this.theaterId = theaterId;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public List<ScreenScheduleResponse> getScreens() {
        return screens;
    }

    public void setScreens(List<ScreenScheduleResponse> screens) {
        this.screens = screens;
    }

    public static class ScreenScheduleResponse {
        private Long screenId;
        private String name;
        private Integer screenNumber;
        private List<ShowResponse> shows;

        public Long getScreenId() {
            return screenId;
        }

        public void setScreenId(Long screenId) {
            this.screenId = screenId;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getScreenNumber() {
            return screenNumber;
        }

        public void setScreenNumber(Integer screenNumber) {
            this.screenNumber = screenNumber;
        }

        public List<ShowResponse> getShows() {
            return shows;
        }

        public void setShows(List<ShowResponse> shows) {
            this.shows = shows;
        }
    }
}
