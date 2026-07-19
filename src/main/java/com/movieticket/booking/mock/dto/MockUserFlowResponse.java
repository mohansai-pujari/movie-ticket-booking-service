package com.movieticket.booking.mock.dto;

import java.math.BigDecimal;
import java.util.List;

public class MockUserFlowResponse {

    private String status;
    private int bookingsCreated;
    private int bookingsCancelled;
    private int paymentInvoicesAvailable;
    private int refundInvoicesAvailable;
    private List<MockBookingOutcome> outcomes;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getBookingsCreated() {
        return bookingsCreated;
    }

    public void setBookingsCreated(int bookingsCreated) {
        this.bookingsCreated = bookingsCreated;
    }

    public int getBookingsCancelled() {
        return bookingsCancelled;
    }

    public void setBookingsCancelled(int bookingsCancelled) {
        this.bookingsCancelled = bookingsCancelled;
    }

    public int getPaymentInvoicesAvailable() {
        return paymentInvoicesAvailable;
    }

    public void setPaymentInvoicesAvailable(int paymentInvoicesAvailable) {
        this.paymentInvoicesAvailable = paymentInvoicesAvailable;
    }

    public int getRefundInvoicesAvailable() {
        return refundInvoicesAvailable;
    }

    public void setRefundInvoicesAvailable(int refundInvoicesAvailable) {
        this.refundInvoicesAvailable = refundInvoicesAvailable;
    }

    public List<MockBookingOutcome> getOutcomes() {
        return outcomes;
    }

    public void setOutcomes(List<MockBookingOutcome> outcomes) {
        this.outcomes = outcomes;
    }

    public static class MockBookingOutcome {
        private String userReference;
        private Long bookingId;
        private String theaterKey;
        private Long showId;
        private String paymentGateway;
        private String discountCode;
        private boolean cancelled;
        private BigDecimal totalPrice;
        private String paymentInvoiceNumber;
        private String refundInvoiceNumber;
        private String note;

        public String getUserReference() {
            return userReference;
        }

        public void setUserReference(String userReference) {
            this.userReference = userReference;
        }

        public Long getBookingId() {
            return bookingId;
        }

        public void setBookingId(Long bookingId) {
            this.bookingId = bookingId;
        }

        public String getTheaterKey() {
            return theaterKey;
        }

        public void setTheaterKey(String theaterKey) {
            this.theaterKey = theaterKey;
        }

        public Long getShowId() {
            return showId;
        }

        public void setShowId(Long showId) {
            this.showId = showId;
        }

        public String getPaymentGateway() {
            return paymentGateway;
        }

        public void setPaymentGateway(String paymentGateway) {
            this.paymentGateway = paymentGateway;
        }

        public String getDiscountCode() {
            return discountCode;
        }

        public void setDiscountCode(String discountCode) {
            this.discountCode = discountCode;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }

        public BigDecimal getTotalPrice() {
            return totalPrice;
        }

        public void setTotalPrice(BigDecimal totalPrice) {
            this.totalPrice = totalPrice;
        }

        public String getPaymentInvoiceNumber() {
            return paymentInvoiceNumber;
        }

        public void setPaymentInvoiceNumber(String paymentInvoiceNumber) {
            this.paymentInvoiceNumber = paymentInvoiceNumber;
        }

        public String getRefundInvoiceNumber() {
            return refundInvoiceNumber;
        }

        public void setRefundInvoiceNumber(String refundInvoiceNumber) {
            this.refundInvoiceNumber = refundInvoiceNumber;
        }

        public String getNote() {
            return note;
        }

        public void setNote(String note) {
            this.note = note;
        }
    }
}
