package com.movieticket.booking.discounts.dto;

import java.math.BigDecimal;

public class DiscountCriteriaDetails {

    private Integer minTickets;
    private BigDecimal minBillAmount;
    private BigDecimal discountPercent;
    private BigDecimal flatAmount;
    private Integer freeTicketCount;
    private boolean appliesToTicketSubtotalOnly = true;
    private boolean convenienceFeeExcluded = true;

    public Integer getMinTickets() {
        return minTickets;
    }

    public void setMinTickets(Integer minTickets) {
        this.minTickets = minTickets;
    }

    public BigDecimal getMinBillAmount() {
        return minBillAmount;
    }

    public void setMinBillAmount(BigDecimal minBillAmount) {
        this.minBillAmount = minBillAmount;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(BigDecimal discountPercent) {
        this.discountPercent = discountPercent;
    }

    public BigDecimal getFlatAmount() {
        return flatAmount;
    }

    public void setFlatAmount(BigDecimal flatAmount) {
        this.flatAmount = flatAmount;
    }

    public Integer getFreeTicketCount() {
        return freeTicketCount;
    }

    public void setFreeTicketCount(Integer freeTicketCount) {
        this.freeTicketCount = freeTicketCount;
    }

    public boolean isAppliesToTicketSubtotalOnly() {
        return appliesToTicketSubtotalOnly;
    }

    public void setAppliesToTicketSubtotalOnly(boolean appliesToTicketSubtotalOnly) {
        this.appliesToTicketSubtotalOnly = appliesToTicketSubtotalOnly;
    }

    public boolean isConvenienceFeeExcluded() {
        return convenienceFeeExcluded;
    }

    public void setConvenienceFeeExcluded(boolean convenienceFeeExcluded) {
        this.convenienceFeeExcluded = convenienceFeeExcluded;
    }
}
