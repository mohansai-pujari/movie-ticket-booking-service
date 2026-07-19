package com.movieticket.booking.pricing.pipeline;

import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.commonutil.enums.PricingTier;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PricingCalculationContext {

    private final Show show;
    private final List<Seat> seats;
    private final DiscountCode discountCode;
    private final boolean applyDiscountCode;

    private List<BigDecimal> ticketUnitPrices = new ArrayList<>();
    private BigDecimal ticketSubtotal = BigDecimal.ZERO;
    private PricingTier dominantTier = PricingTier.REGULAR;
    private BigDecimal tierMultiplier = BigDecimal.ONE;
    private boolean weekendSurgeApplied;
    private BigDecimal weekendSurgePercent = BigDecimal.ZERO;
    private int ticketCount;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal ticketAfterDiscount = BigDecimal.ZERO;
    private BigDecimal convenienceTotal = BigDecimal.ZERO;
    private BigDecimal gstOnTicket = BigDecimal.ZERO;
    private BigDecimal gstOnConvenienceFee = BigDecimal.ZERO;
    private BigDecimal totalPrice = BigDecimal.ZERO;

    public PricingCalculationContext(Show show, List<Seat> seats, DiscountCode discountCode,
                                     boolean applyDiscountCode) {
        if (seats == null || seats.isEmpty()) {
            throw new ValidationException("At least one seat is required for pricing");
        }
        this.show = show;
        this.seats = List.copyOf(seats);
        this.discountCode = discountCode;
        this.applyDiscountCode = applyDiscountCode;
        this.ticketCount = seats.size();
    }

    public Show show() {
        return show;
    }

    public List<Seat> seats() {
        return seats;
    }

    public DiscountCode discountCode() {
        return discountCode;
    }

    public boolean applyDiscountCode() {
        return applyDiscountCode;
    }

    public List<BigDecimal> ticketUnitPrices() {
        return ticketUnitPrices;
    }

    public void setTicketUnitPrices(List<BigDecimal> ticketUnitPrices) {
        this.ticketUnitPrices = ticketUnitPrices;
    }

    public BigDecimal ticketSubtotal() {
        return ticketSubtotal;
    }

    public void setTicketSubtotal(BigDecimal ticketSubtotal) {
        this.ticketSubtotal = ticketSubtotal;
    }

    public PricingTier dominantTier() {
        return dominantTier;
    }

    public void setDominantTier(PricingTier dominantTier) {
        this.dominantTier = dominantTier;
    }

    public BigDecimal tierMultiplier() {
        return tierMultiplier;
    }

    public void setTierMultiplier(BigDecimal tierMultiplier) {
        this.tierMultiplier = tierMultiplier;
    }

    public boolean weekendSurgeApplied() {
        return weekendSurgeApplied;
    }

    public void setWeekendSurgeApplied(boolean weekendSurgeApplied) {
        this.weekendSurgeApplied = weekendSurgeApplied;
    }

    public BigDecimal weekendSurgePercent() {
        return weekendSurgePercent;
    }

    public void setWeekendSurgePercent(BigDecimal weekendSurgePercent) {
        this.weekendSurgePercent = weekendSurgePercent;
    }

    public int ticketCount() {
        return ticketCount;
    }

    public BigDecimal discountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal ticketAfterDiscount() {
        return ticketAfterDiscount;
    }

    public void setTicketAfterDiscount(BigDecimal ticketAfterDiscount) {
        this.ticketAfterDiscount = ticketAfterDiscount;
    }

    public BigDecimal convenienceTotal() {
        return convenienceTotal;
    }

    public void setConvenienceTotal(BigDecimal convenienceTotal) {
        this.convenienceTotal = convenienceTotal;
    }

    public BigDecimal gstOnTicket() {
        return gstOnTicket;
    }

    public void setGstOnTicket(BigDecimal gstOnTicket) {
        this.gstOnTicket = gstOnTicket;
    }

    public BigDecimal gstOnConvenienceFee() {
        return gstOnConvenienceFee;
    }

    public void setGstOnConvenienceFee(BigDecimal gstOnConvenienceFee) {
        this.gstOnConvenienceFee = gstOnConvenienceFee;
    }

    public BigDecimal totalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public PriceBreakdown toPriceBreakdown() {
        BigDecimal minBase = seats.stream().map(Seat::getBasePrice).min(Comparator.naturalOrder()).orElseThrow();
        BigDecimal maxBase = seats.stream().map(Seat::getBasePrice).max(Comparator.naturalOrder()).orElseThrow();

        PriceBreakdown breakdown = new PriceBreakdown();
        breakdown.setBaseShowPrice(minBase);
        breakdown.setMinSeatPrice(minBase);
        breakdown.setMaxSeatPrice(maxBase);
        breakdown.setTier(dominantTier);
        breakdown.setTierMultiplier(tierMultiplier);
        breakdown.setWeekendSurgeApplied(weekendSurgeApplied);
        breakdown.setWeekendSurgePercent(weekendSurgeApplied ? weekendSurgePercent : PricingPipelineSupport.zeroMoney());
        breakdown.setTicketCount(ticketCount);
        breakdown.setTicketPriceBeforeDiscount(ticketSubtotal);
        breakdown.setDiscountCode(discountCode != null ? discountCode.getCode() : null);
        breakdown.setDiscountType(discountCode != null ? discountCode.getDiscountType() : null);
        breakdown.setDiscountAmount(discountAmount);
        breakdown.setTicketPriceAfterDiscount(ticketAfterDiscount);
        breakdown.setConvenienceFee(convenienceTotal);
        breakdown.setGstOnTicket(gstOnTicket);
        breakdown.setGstOnConvenienceFee(gstOnConvenienceFee);
        breakdown.setTotalPrice(totalPrice);
        if (seats.size() == 1) {
            breakdown.setSeatBasePrice(seats.get(0).getBasePrice());
        }
        return breakdown;
    }
}
