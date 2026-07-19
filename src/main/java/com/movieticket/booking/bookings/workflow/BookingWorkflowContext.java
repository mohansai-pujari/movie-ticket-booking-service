package com.movieticket.booking.bookings.workflow;

import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.payment.gateway.PaymentResult;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;

import java.math.BigDecimal;
import java.util.List;

public class BookingWorkflowContext {

    private final BookingRequest request;
    private final String idempotencyKey;
    private final String workflowId;

    private Show show;
    private Seat seat;
    private List<Seat> seats;
    private BigDecimal totalPrice;
    private PriceBreakdown priceBreakdown;
    private Booking booking;
    private PaymentResult paymentResult;

    public BookingWorkflowContext(BookingRequest request, String idempotencyKey, String workflowId) {
        this.request = request;
        this.idempotencyKey = idempotencyKey;
        this.workflowId = workflowId;
    }

    public BookingRequest getRequest() {
        return request;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getWorkflowId() {
        return workflowId;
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

    public List<Seat> getSeats() {
        return seats;
    }

    public void setSeats(List<Seat> seats) {
        this.seats = seats;
    }

    public List<Long> getSeatIds() {
        return request.resolveSeatIds();
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public PriceBreakdown getPriceBreakdown() {
        return priceBreakdown;
    }

    public void setPriceBreakdown(PriceBreakdown priceBreakdown) {
        this.priceBreakdown = priceBreakdown;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public PaymentResult getPaymentResult() {
        return paymentResult;
    }

    public void setPaymentResult(PaymentResult paymentResult) {
        this.paymentResult = paymentResult;
    }

    public Long getBookingId() {
        return booking != null ? booking.getId() : null;
    }
}
