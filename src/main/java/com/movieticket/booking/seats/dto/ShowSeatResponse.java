package com.movieticket.booking.seats.dto;

import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import com.movieticket.booking.pricing.dto.PriceBreakdown;

import java.math.BigDecimal;

public class ShowSeatResponse {

    private Long seatId;
    private String rowLabel;
    private Integer seatNumber;
    private String seatLabel;
    private String seatCategory;
    private BigDecimal basePrice;
    private ShowSeatStatus status;
    private PriceBreakdown pricing;

    public Long getSeatId() {
        return seatId;
    }

    public void setSeatId(Long seatId) {
        this.seatId = seatId;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public void setRowLabel(String rowLabel) {
        this.rowLabel = rowLabel;
    }

    public Integer getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(Integer seatNumber) {
        this.seatNumber = seatNumber;
    }

    public String getSeatLabel() {
        return seatLabel;
    }

    public void setSeatLabel(String seatLabel) {
        this.seatLabel = seatLabel;
    }

    public String getSeatCategory() {
        return seatCategory;
    }

    public void setSeatCategory(String seatCategory) {
        this.seatCategory = seatCategory;
    }

    /** @deprecated use {@link #getSeatCategory()} */
    @Deprecated
    public String getSeatType() {
        return seatCategory;
    }

    /** @deprecated use {@link #setSeatCategory(String)} */
    @Deprecated
    public void setSeatType(String seatType) {
        this.seatCategory = seatType;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public ShowSeatStatus getStatus() {
        return status;
    }

    public void setStatus(ShowSeatStatus status) {
        this.status = status;
    }

    public PriceBreakdown getPricing() {
        return pricing;
    }

    public void setPricing(PriceBreakdown pricing) {
        this.pricing = pricing;
    }
}
