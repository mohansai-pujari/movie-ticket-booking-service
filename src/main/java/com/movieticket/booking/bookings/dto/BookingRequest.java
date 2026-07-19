package com.movieticket.booking.bookings.dto;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class BookingRequest {

    @NotBlank
    private String userReference;

    @NotNull
    private Long showId;

    private Long seatId;

    private List<Long> seatIds = new ArrayList<>();

    @NotNull
    private PaymentGateway paymentGateway;

    private PaymentFailureScenario simulateFailure = PaymentFailureScenario.NONE;

    private String discountCode;

    public List<Long> resolveSeatIds() {
        if (seatIds != null && !seatIds.isEmpty()) {
            return seatIds.stream().filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        }
        if (seatId != null) {
            return List.of(seatId);
        }
        return Collections.emptyList();
    }

    public String getUserReference() {
        return userReference;
    }

    public void setUserReference(String userReference) {
        this.userReference = userReference;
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

    public PaymentGateway getPaymentGateway() {
        return paymentGateway;
    }

    public void setPaymentGateway(PaymentGateway paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    public PaymentFailureScenario getSimulateFailure() {
        return simulateFailure;
    }

    public void setSimulateFailure(PaymentFailureScenario simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public void setDiscountCode(String discountCode) {
        this.discountCode = discountCode;
    }
}
