package com.movieticket.booking.bookings.dto;

import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.PaymentStatus;
import com.movieticket.booking.pricing.dto.PriceBreakdown;

import java.math.BigDecimal;
import java.util.List;

public class BookingResponse {

    private Long bookingId;
    private BookingStatus status;
    private Long showId;
    private Long seatId;
    private List<Long> seatIds;
    private List<BookingTicketResponse> tickets;
    private Integer ticketCount;
    private BigDecimal totalPrice;
    private PriceBreakdown pricing;
    private PaymentInfo payment;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public Long getShowId() {
        return showId;
    }

    public void setShowId(Long showId) {
        this.showId = showId;
    }

    public Long getSeatId() {
        return seatId;
    }

    public void setSeatId(Long seatId) {
        this.seatId = seatId;
    }

    public List<Long> getSeatIds() {
        return seatIds;
    }

    public void setSeatIds(List<Long> seatIds) {
        this.seatIds = seatIds;
    }

    public List<BookingTicketResponse> getTickets() {
        return tickets;
    }

    public void setTickets(List<BookingTicketResponse> tickets) {
        this.tickets = tickets;
    }

    public Integer getTicketCount() {
        return ticketCount;
    }

    public void setTicketCount(Integer ticketCount) {
        this.ticketCount = ticketCount;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public PriceBreakdown getPricing() {
        return pricing;
    }

    public void setPricing(PriceBreakdown pricing) {
        this.pricing = pricing;
    }

    public PaymentInfo getPayment() {
        return payment;
    }

    public void setPayment(PaymentInfo payment) {
        this.payment = payment;
    }

    public static class PaymentInfo {
        private PaymentGateway gateway;
        private PaymentStatus status;
        private String gatewayTxnId;
        private String failureCode;
        private String failureMessage;

        public PaymentGateway getGateway() {
            return gateway;
        }

        public void setGateway(PaymentGateway gateway) {
            this.gateway = gateway;
        }

        public PaymentStatus getStatus() {
            return status;
        }

        public void setStatus(PaymentStatus status) {
            this.status = status;
        }

        public String getGatewayTxnId() {
            return gatewayTxnId;
        }

        public void setGatewayTxnId(String gatewayTxnId) {
            this.gatewayTxnId = gatewayTxnId;
        }

        public String getFailureCode() {
            return failureCode;
        }

        public void setFailureCode(String failureCode) {
            this.failureCode = failureCode;
        }

        public String getFailureMessage() {
            return failureMessage;
        }

        public void setFailureMessage(String failureMessage) {
            this.failureMessage = failureMessage;
        }
    }
}
