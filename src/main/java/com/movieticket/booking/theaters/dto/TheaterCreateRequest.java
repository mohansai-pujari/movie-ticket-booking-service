package com.movieticket.booking.theaters.dto;

import com.movieticket.booking.commonutil.enums.TheaterType;

public class TheaterCreateRequest {

    private String name;
    private String address;
    private String city;
    private TheaterType theaterType;
    private Integer screenCount;
    private Boolean dynamicPricingEnabled;
    private Boolean cancellationEnabled;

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

    public Boolean getDynamicPricingEnabled() {
        return dynamicPricingEnabled;
    }

    public void setDynamicPricingEnabled(Boolean dynamicPricingEnabled) {
        this.dynamicPricingEnabled = dynamicPricingEnabled;
    }

    public Boolean getCancellationEnabled() {
        return cancellationEnabled;
    }

    public void setCancellationEnabled(Boolean cancellationEnabled) {
        this.cancellationEnabled = cancellationEnabled;
    }
}
