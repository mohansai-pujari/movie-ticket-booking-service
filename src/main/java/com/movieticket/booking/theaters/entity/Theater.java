package com.movieticket.booking.theaters.entity;

import com.movieticket.booking.commonutil.entity.BaseEntity;
import com.movieticket.booking.commonutil.enums.TheaterType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "theaters")
public class Theater extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(name = "theater_type", nullable = false)
    private TheaterType theaterType = TheaterType.SINGLE_SCREEN;

    @Column(nullable = false)
    private Integer screenCount;

    @Column(nullable = false)
    private boolean dynamicPricingEnabled = false;

    @Column(nullable = false)
    private boolean cancellationEnabled = false;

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

    /** @deprecated use {@link #getAddress()} */
    @Deprecated
    public String getLocation() {
        return address;
    }

    /** @deprecated use {@link #setAddress(String)} */
    @Deprecated
    public void setLocation(String location) {
        this.address = location;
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
}
