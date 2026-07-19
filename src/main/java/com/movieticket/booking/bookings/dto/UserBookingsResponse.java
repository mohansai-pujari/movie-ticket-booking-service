package com.movieticket.booking.bookings.dto;
import java.util.ArrayList;
import java.util.List;

public class UserBookingsResponse {

    private String userReference;
    private String eventFilter;
    private List<UserBookingSummaryResponse> bookings = new ArrayList<>();

    public String getUserReference() {
        return userReference;
    }

    public void setUserReference(String userReference) {
        this.userReference = userReference;
    }

    public String getEventFilter() {
        return eventFilter;
    }

    public void setEventFilter(String eventFilter) {
        this.eventFilter = eventFilter;
    }

    public List<UserBookingSummaryResponse> getBookings() {
        return bookings;
    }

    public void setBookings(List<UserBookingSummaryResponse> bookings) {
        this.bookings = bookings;
    }
}
