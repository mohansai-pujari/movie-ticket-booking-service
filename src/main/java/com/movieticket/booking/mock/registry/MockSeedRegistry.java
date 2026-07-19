package com.movieticket.booking.mock.registry;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MockSeedRegistry {

    private final AtomicBoolean adminSeeded = new AtomicBoolean(false);
    private final AtomicBoolean userFlowSeeded = new AtomicBoolean(false);

    private final List<Long> movieIds = new ArrayList<>();
    private final Map<String, Long> theaterIdsByKey = new LinkedHashMap<>();
    private final Map<String, List<Long>> showIdsByTheaterKey = new LinkedHashMap<>();
    private final List<Long> discountCodeIds = new ArrayList<>();
    private final List<Long> bookingIds = new ArrayList<>();
    private final List<Long> cancelledBookingIds = new ArrayList<>();

    public boolean isAdminSeeded() {
        return adminSeeded.get();
    }

    public void markAdminSeeded() {
        adminSeeded.set(true);
    }

    public boolean isUserFlowSeeded() {
        return userFlowSeeded.get();
    }

    public void markUserFlowSeeded() {
        userFlowSeeded.set(true);
    }

    public void reset() {
        adminSeeded.set(false);
        userFlowSeeded.set(false);
        movieIds.clear();
        theaterIdsByKey.clear();
        showIdsByTheaterKey.clear();
        discountCodeIds.clear();
        bookingIds.clear();
        cancelledBookingIds.clear();
    }

    public void addMovieId(Long movieId) {
        movieIds.add(movieId);
    }

    public List<Long> getMovieIds() {
        return Collections.unmodifiableList(movieIds);
    }

    public void registerTheater(String key, Long theaterId) {
        theaterIdsByKey.put(key, theaterId);
    }

    public Long getTheaterId(String key) {
        return theaterIdsByKey.get(key);
    }

    public Map<String, Long> getTheaterIdsByKey() {
        return Collections.unmodifiableMap(theaterIdsByKey);
    }

    public void addShowId(String theaterKey, Long showId) {
        showIdsByTheaterKey.computeIfAbsent(theaterKey, ignored -> new ArrayList<>()).add(showId);
    }

    public List<Long> getShowIds(String theaterKey) {
        return showIdsByTheaterKey.getOrDefault(theaterKey, List.of());
    }

    public void addDiscountCodeId(Long discountCodeId) {
        discountCodeIds.add(discountCodeId);
    }

    public void addBookingId(Long bookingId) {
        bookingIds.add(bookingId);
    }

    public void addCancelledBookingId(Long bookingId) {
        cancelledBookingIds.add(bookingId);
    }

    public List<Long> getBookingIds() {
        return Collections.unmodifiableList(bookingIds);
    }

    public List<Long> getCancelledBookingIds() {
        return Collections.unmodifiableList(cancelledBookingIds);
    }

    public int getShowCount() {
        return showIdsByTheaterKey.values().stream().mapToInt(List::size).sum();
    }
}
