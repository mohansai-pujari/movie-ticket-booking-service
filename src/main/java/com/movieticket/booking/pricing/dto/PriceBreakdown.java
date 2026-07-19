package com.movieticket.booking.pricing.dto;
import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.enums.PricingTier;

import java.math.BigDecimal;

public class PriceBreakdown {

    private BigDecimal baseShowPrice;
    private PricingTier tier;
    private BigDecimal tierMultiplier;
    private boolean weekendSurgeApplied;
    private BigDecimal weekendSurgePercent;
    private Integer ticketCount;
    private BigDecimal ticketPriceBeforeDiscount;
    private String discountCode;
    private DiscountType discountType;
    private BigDecimal discountAmount;
    private BigDecimal ticketPriceAfterDiscount;
    private BigDecimal convenienceFee;
    private BigDecimal gstOnTicket;
    private BigDecimal gstOnConvenienceFee;
    private BigDecimal totalPrice;
    private BigDecimal minSeatPrice;
    private BigDecimal maxSeatPrice;
    private BigDecimal seatBasePrice;

    public BigDecimal getBaseShowPrice() {
        return baseShowPrice;
    }

    public void setBaseShowPrice(BigDecimal baseShowPrice) {
        this.baseShowPrice = baseShowPrice;
    }

    public PricingTier getTier() {
        return tier;
    }

    public void setTier(PricingTier tier) {
        this.tier = tier;
    }

    public BigDecimal getTierMultiplier() {
        return tierMultiplier;
    }

    public void setTierMultiplier(BigDecimal tierMultiplier) {
        this.tierMultiplier = tierMultiplier;
    }

    public boolean isWeekendSurgeApplied() {
        return weekendSurgeApplied;
    }

    public void setWeekendSurgeApplied(boolean weekendSurgeApplied) {
        this.weekendSurgeApplied = weekendSurgeApplied;
    }

    public BigDecimal getWeekendSurgePercent() {
        return weekendSurgePercent;
    }

    public void setWeekendSurgePercent(BigDecimal weekendSurgePercent) {
        this.weekendSurgePercent = weekendSurgePercent;
    }

    public Integer getTicketCount() {
        return ticketCount;
    }

    public void setTicketCount(Integer ticketCount) {
        this.ticketCount = ticketCount;
    }

    public BigDecimal getTicketPriceBeforeDiscount() {
        return ticketPriceBeforeDiscount;
    }

    public void setTicketPriceBeforeDiscount(BigDecimal ticketPriceBeforeDiscount) {
        this.ticketPriceBeforeDiscount = ticketPriceBeforeDiscount;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public void setDiscountCode(String discountCode) {
        this.discountCode = discountCode;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getTicketPriceAfterDiscount() {
        return ticketPriceAfterDiscount;
    }

    public void setTicketPriceAfterDiscount(BigDecimal ticketPriceAfterDiscount) {
        this.ticketPriceAfterDiscount = ticketPriceAfterDiscount;
    }

    public BigDecimal getConvenienceFee() {
        return convenienceFee;
    }

    public void setConvenienceFee(BigDecimal convenienceFee) {
        this.convenienceFee = convenienceFee;
    }

    public BigDecimal getGstOnTicket() {
        return gstOnTicket;
    }

    public void setGstOnTicket(BigDecimal gstOnTicket) {
        this.gstOnTicket = gstOnTicket;
    }

    public BigDecimal getGstOnConvenienceFee() {
        return gstOnConvenienceFee;
    }

    public void setGstOnConvenienceFee(BigDecimal gstOnConvenienceFee) {
        this.gstOnConvenienceFee = gstOnConvenienceFee;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public BigDecimal getMinSeatPrice() {
        return minSeatPrice;
    }

    public void setMinSeatPrice(BigDecimal minSeatPrice) {
        this.minSeatPrice = minSeatPrice;
    }

    public BigDecimal getMaxSeatPrice() {
        return maxSeatPrice;
    }

    public void setMaxSeatPrice(BigDecimal maxSeatPrice) {
        this.maxSeatPrice = maxSeatPrice;
    }

    public BigDecimal getSeatBasePrice() {
        return seatBasePrice;
    }

    public void setSeatBasePrice(BigDecimal seatBasePrice) {
        this.seatBasePrice = seatBasePrice;
    }
}
