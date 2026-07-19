package com.movieticket.booking.theaters.dto;

public class ScreenResponse {

    private Long id;
    private Long theaterId;
    private String name;
    private Integer screenNumber;
    private Integer seatCount;
    private PriceRangeDto priceRange;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTheaterId() {
        return theaterId;
    }

    public void setTheaterId(Long theaterId) {
        this.theaterId = theaterId;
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

    public Integer getSeatCount() {
        return seatCount;
    }

    public void setSeatCount(Integer seatCount) {
        this.seatCount = seatCount;
    }

    public PriceRangeDto getPriceRange() {
        return priceRange;
    }

    public void setPriceRange(PriceRangeDto priceRange) {
        this.priceRange = priceRange;
    }
}
