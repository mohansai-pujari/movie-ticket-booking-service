package com.movieticket.booking.theaters.dto;

import java.math.BigDecimal;

public class PriceRangeDto {

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    public PriceRangeDto() {
    }

    public PriceRangeDto(BigDecimal minPrice, BigDecimal maxPrice) {
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }
}
