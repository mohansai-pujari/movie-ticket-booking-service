package com.movieticket.booking.bookings.entity;

import com.movieticket.booking.commonutil.entity.BaseEntity;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.enums.PricingTier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @Column(nullable = false)
    private String userReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    @Column(nullable = false)
    private BigDecimal ticketPriceBeforeDiscount;

    @Column(nullable = false)
    private BigDecimal ticketPriceAfterDiscount;

    @Column(nullable = false)
    private BigDecimal convenienceFee;

    @Column(nullable = false)
    private BigDecimal gstOnTicket;

    @Column(nullable = false)
    private BigDecimal gstOnConvenienceFee;

    private BigDecimal discountAmount;

    private String discountCode;

    @Enumerated(EnumType.STRING)
    private DiscountType discountType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PricingTier pricingTier;

    @Column(nullable = false)
    private boolean weekendSurgeApplied;

    @Column(nullable = false)
    private int ticketCount = 1;

    @Column(unique = true)
    private String idempotencyKey;

    public String getUserReference() {
        return userReference;
    }

    public void setUserReference(String userReference) {
        this.userReference = userReference;
    }

    public Show getShow() {
        return show;
    }

    public void setShow(Show show) {
        this.show = show;
    }

    public Seat getSeat() {
        return seat;
    }

    public void setSeat(Seat seat) {
        this.seat = seat;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public BigDecimal getTicketPriceBeforeDiscount() {
        return ticketPriceBeforeDiscount;
    }

    public void setTicketPriceBeforeDiscount(BigDecimal ticketPriceBeforeDiscount) {
        this.ticketPriceBeforeDiscount = ticketPriceBeforeDiscount;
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

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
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

    public PricingTier getPricingTier() {
        return pricingTier;
    }

    public void setPricingTier(PricingTier pricingTier) {
        this.pricingTier = pricingTier;
    }

    public boolean isWeekendSurgeApplied() {
        return weekendSurgeApplied;
    }

    public void setWeekendSurgeApplied(boolean weekendSurgeApplied) {
        this.weekendSurgeApplied = weekendSurgeApplied;
    }

    public int getTicketCount() {
        return ticketCount;
    }

    public void setTicketCount(int ticketCount) {
        this.ticketCount = ticketCount;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
