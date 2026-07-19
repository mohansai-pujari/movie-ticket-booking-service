package com.movieticket.booking.seats.dto;

public class BulkSeatCreateResponse {

    private Long theaterId;
    private Long screenId;
    private int seatsCreated;
    private int totalSeats;

    public Long getTheaterId() {
        return theaterId;
    }

    public void setTheaterId(Long theaterId) {
        this.theaterId = theaterId;
    }

    public Long getScreenId() {
        return screenId;
    }

    public void setScreenId(Long screenId) {
        this.screenId = screenId;
    }

    public int getSeatsCreated() {
        return seatsCreated;
    }

    public void setSeatsCreated(int seatsCreated) {
        this.seatsCreated = seatsCreated;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }
}
