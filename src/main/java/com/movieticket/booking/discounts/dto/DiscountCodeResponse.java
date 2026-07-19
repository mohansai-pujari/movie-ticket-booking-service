package com.movieticket.booking.discounts.dto;

import com.movieticket.booking.commonutil.enums.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DiscountCodeResponse {

    private Long id;
    private String code;
    private DiscountType discountType;
    private BigDecimal discountPercent;
    private BigDecimal flatAmount;
    private Integer minTickets;
    private BigDecimal minBillAmount;
    private Integer freeTicketCount;
    private boolean active;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    private String description;
    private String criteria;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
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

    public Integer getFreeTicketCount() {
        return freeTicketCount;
    }

    public void setFreeTicketCount(Integer freeTicketCount) {
        this.freeTicketCount = freeTicketCount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDateTime validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDateTime getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDateTime validTo) {
        this.validTo = validTo;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCriteria() {
        return criteria;
    }

    public void setCriteria(String criteria) {
        this.criteria = criteria;
    }
}
