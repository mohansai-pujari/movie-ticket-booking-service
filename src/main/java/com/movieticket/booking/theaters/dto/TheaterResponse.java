package com.movieticket.booking.theaters.dto;

import com.movieticket.booking.commonutil.enums.CancellationAvailability;
import com.movieticket.booking.commonutil.enums.TheaterType;

import java.util.List;

public class TheaterResponse {

    private Long id;
    private String name;
    private String address;
    private String city;
    private TheaterType theaterType;
    private Integer screenCount;
    private boolean dynamicPricingEnabled;
    private boolean cancellationEnabled;
    private CancellationAvailability cancellation;
    private PriceRangeDto priceRange;
    private List<ScreenResponse> screens;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public TheaterType getTheaterType() {
        return theaterType;
    }

    public void setTheaterType(TheaterType theaterType) {
        this.theaterType = theaterType;
    }

    public Integer getScreenCount() {
        return screenCount;
    }

    public void setScreenCount(Integer screenCount) {
        this.screenCount = screenCount;
    }

    public boolean isDynamicPricingEnabled() {
        return dynamicPricingEnabled;
    }

    public void setDynamicPricingEnabled(boolean dynamicPricingEnabled) {
        this.dynamicPricingEnabled = dynamicPricingEnabled;
    }

    public boolean isCancellationEnabled() {
        return cancellationEnabled;
    }

    public void setCancellationEnabled(boolean cancellationEnabled) {
        this.cancellationEnabled = cancellationEnabled;
    }

    public CancellationAvailability getCancellation() {
        return cancellation;
    }

    public void setCancellation(CancellationAvailability cancellation) {
        this.cancellation = cancellation;
    }

    public PriceRangeDto getPriceRange() {
        return priceRange;
    }

    public void setPriceRange(PriceRangeDto priceRange) {
        this.priceRange = priceRange;
    }

    public List<ScreenResponse> getScreens() {
        return screens;
    }

    public void setScreens(List<ScreenResponse> screens) {
        this.screens = screens;
    }
}
