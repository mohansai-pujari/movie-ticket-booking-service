package com.movieticket.booking.mock.model;

import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.enums.TheaterType;

import java.math.BigDecimal;
import java.util.List;

public final class MockDataModels {

    private MockDataModels() {
    }

    public record LocationsFile(List<LocationDefinition> locations) {
    }

    public record LocationDefinition(String city, String tier, String description) {
    }

    public record MoviesFile(List<MovieDefinition> movies) {
    }

    public record MovieDefinition(String title, Integer durationMinutes, String genre, String rating) {
    }

    public record TheatersFile(List<TheaterDefinition> theaters) {
    }

    public record TheaterDefinition(
            String key,
            String name,
            String address,
            String city,
            String locationTier,
            TheaterType theaterType,
            Integer screenCount,
            Boolean cancellationEnabled,
            Boolean dynamicPricingEnabled,
            Boolean largePremiumScreen,
            Boolean smallPremiumScreen) {
    }

    public record DiscountCodesFile(List<DiscountCodeDefinition> discountCodes) {
    }

    public record DiscountCodeDefinition(
            String code,
            DiscountType discountType,
            BigDecimal discountPercent,
            BigDecimal flatAmount,
            Integer minTickets,
            BigDecimal minBillAmount,
            Integer freeTicketCount,
            String description,
            String criteria,
            Boolean active) {
    }

    public record UserBookingsFile(List<BookingScenario> scenarios) {
    }

    public record BookingScenario(
            String userReference,
            String theaterKey,
            String seatType,
            String paymentGateway,
            String discountCode,
            Integer seatCount,
            Boolean cancel) {
    }
}
