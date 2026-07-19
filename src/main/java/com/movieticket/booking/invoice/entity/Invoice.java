package com.movieticket.booking.invoice.entity;

import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.commonutil.entity.BaseEntity;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceType type;

    @Column(nullable = false)
    private String userReference;

    @Column(nullable = false)
    private String movieTitle;

    @Column(nullable = false)
    private String theaterName;

    @Column(nullable = false)
    private String theaterLocation;

    @Column(nullable = false)
    private LocalDateTime showStartTime;

    @Column(nullable = false)
    private Integer movieDurationMinutes;

    @Column(nullable = false)
    private String seatLabel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PricingTier pricingTier;

    @Column(nullable = false)
    private BigDecimal baseShowPrice;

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

    @Column(nullable = false)
    private boolean weekendSurgeApplied;

    @Column(nullable = false)
    private BigDecimal totalAmount;

    /** Refund invoices: ticket + ticket GST only (excludes convenience fee). */
    private BigDecimal refundableAmount;

    @Enumerated(EnumType.STRING)
    private PaymentGateway paymentGateway;

    private String gatewayTxnId;

    private String refundGatewayTxnId;

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public InvoiceType getType() {
        return type;
    }

    public void setType(InvoiceType type) {
        this.type = type;
    }

    public String getUserReference() {
        return userReference;
    }

    public void setUserReference(String userReference) {
        this.userReference = userReference;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public void setMovieTitle(String movieTitle) {
        this.movieTitle = movieTitle;
    }

    public String getTheaterName() {
        return theaterName;
    }

    public void setTheaterName(String theaterName) {
        this.theaterName = theaterName;
    }

    public String getTheaterLocation() {
        return theaterLocation;
    }

    public void setTheaterLocation(String theaterLocation) {
        this.theaterLocation = theaterLocation;
    }

    public LocalDateTime getShowStartTime() {
        return showStartTime;
    }

    public void setShowStartTime(LocalDateTime showStartTime) {
        this.showStartTime = showStartTime;
    }

    public Integer getMovieDurationMinutes() {
        return movieDurationMinutes;
    }

    public void setMovieDurationMinutes(Integer movieDurationMinutes) {
        this.movieDurationMinutes = movieDurationMinutes;
    }

    public String getSeatLabel() {
        return seatLabel;
    }

    public void setSeatLabel(String seatLabel) {
        this.seatLabel = seatLabel;
    }

    public PricingTier getPricingTier() {
        return pricingTier;
    }

    public void setPricingTier(PricingTier pricingTier) {
        this.pricingTier = pricingTier;
    }

    public BigDecimal getBaseShowPrice() {
        return baseShowPrice;
    }

    public void setBaseShowPrice(BigDecimal baseShowPrice) {
        this.baseShowPrice = baseShowPrice;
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

    public boolean isWeekendSurgeApplied() {
        return weekendSurgeApplied;
    }

    public void setWeekendSurgeApplied(boolean weekendSurgeApplied) {
        this.weekendSurgeApplied = weekendSurgeApplied;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getRefundableAmount() {
        return refundableAmount;
    }

    public void setRefundableAmount(BigDecimal refundableAmount) {
        this.refundableAmount = refundableAmount;
    }

    public PaymentGateway getPaymentGateway() {
        return paymentGateway;
    }

    public void setPaymentGateway(PaymentGateway paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    public String getGatewayTxnId() {
        return gatewayTxnId;
    }

    public void setGatewayTxnId(String gatewayTxnId) {
        this.gatewayTxnId = gatewayTxnId;
    }

    public String getRefundGatewayTxnId() {
        return refundGatewayTxnId;
    }

    public void setRefundGatewayTxnId(String refundGatewayTxnId) {
        this.refundGatewayTxnId = refundGatewayTxnId;
    }
}
