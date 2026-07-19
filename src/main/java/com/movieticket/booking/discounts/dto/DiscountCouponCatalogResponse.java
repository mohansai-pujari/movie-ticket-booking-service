package com.movieticket.booking.discounts.dto;

import com.movieticket.booking.commonutil.enums.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DiscountCouponCatalogResponse {

    private Long id;
    private String code;
    private String description;
    private DiscountType discountType;
    private String voucherTypeLabel;
    private String voucherCategory;
    private String criteria;
    private DiscountCriteriaDetails criteriaDetails;
    private String benefitSummary;
    private BigDecimal discountPercent;
    private BigDecimal flatAmount;
    private Integer minTickets;
    private BigDecimal minBillAmount;
    private Integer freeTicketCount;
    private boolean active;
    private boolean currentlyValid;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public String getVoucherTypeLabel() {
        return voucherTypeLabel;
    }

    public void setVoucherTypeLabel(String voucherTypeLabel) {
        this.voucherTypeLabel = voucherTypeLabel;
    }

    public String getVoucherCategory() {
        return voucherCategory;
    }

    public void setVoucherCategory(String voucherCategory) {
        this.voucherCategory = voucherCategory;
    }

    public String getCriteria() {
        return criteria;
    }

    public void setCriteria(String criteria) {
        this.criteria = criteria;
    }

    public DiscountCriteriaDetails getCriteriaDetails() {
        return criteriaDetails;
    }

    public void setCriteriaDetails(DiscountCriteriaDetails criteriaDetails) {
        this.criteriaDetails = criteriaDetails;
    }

    public String getBenefitSummary() {
        return benefitSummary;
    }

    public void setBenefitSummary(String benefitSummary) {
        this.benefitSummary = benefitSummary;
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

    public boolean isCurrentlyValid() {
        return currentlyValid;
    }

    public void setCurrentlyValid(boolean currentlyValid) {
        this.currentlyValid = currentlyValid;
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
}
