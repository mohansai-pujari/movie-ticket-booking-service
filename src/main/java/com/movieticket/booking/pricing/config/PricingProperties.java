package com.movieticket.booking.pricing.config;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.pricing")
public class PricingProperties {

    private BigDecimal convenienceFeePerTicket = new BigDecimal("18.50");
    private BigDecimal gstPercentOnTicket = new BigDecimal("18");
    private BigDecimal gstPercentOnConvenienceFee = new BigDecimal("18");
    private BigDecimal regularSeatMultiplier = BigDecimal.ONE;
    private BigDecimal premiumSeatMultiplier = new BigDecimal("1.5");
    private BigDecimal weekendSurgePercent = new BigDecimal("50.0");

    public BigDecimal getConvenienceFeePerTicket() {
        return convenienceFeePerTicket;
    }

    public void setConvenienceFeePerTicket(BigDecimal convenienceFeePerTicket) {
        this.convenienceFeePerTicket = convenienceFeePerTicket;
    }

    public BigDecimal getGstPercentOnTicket() {
        return gstPercentOnTicket;
    }

    public void setGstPercentOnTicket(BigDecimal gstPercentOnTicket) {
        this.gstPercentOnTicket = gstPercentOnTicket;
    }

    public BigDecimal getGstPercentOnConvenienceFee() {
        return gstPercentOnConvenienceFee;
    }

    public void setGstPercentOnConvenienceFee(BigDecimal gstPercentOnConvenienceFee) {
        this.gstPercentOnConvenienceFee = gstPercentOnConvenienceFee;
    }

    public BigDecimal getRegularSeatMultiplier() {
        return regularSeatMultiplier;
    }

    public void setRegularSeatMultiplier(BigDecimal regularSeatMultiplier) {
        this.regularSeatMultiplier = regularSeatMultiplier;
    }

    public BigDecimal getPremiumSeatMultiplier() {
        return premiumSeatMultiplier;
    }

    public void setPremiumSeatMultiplier(BigDecimal premiumSeatMultiplier) {
        this.premiumSeatMultiplier = premiumSeatMultiplier;
    }

    public BigDecimal getWeekendSurgePercent() {
        return weekendSurgePercent;
    }

    public void setWeekendSurgePercent(BigDecimal weekendSurgePercent) {
        this.weekendSurgePercent = weekendSurgePercent;
    }
}
