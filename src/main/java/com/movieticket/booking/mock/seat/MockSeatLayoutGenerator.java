package com.movieticket.booking.mock.seat;

import com.movieticket.booking.commonutil.enums.SeatType;
import com.movieticket.booking.commonutil.enums.TheaterType;
import com.movieticket.booking.mock.model.MockDataModels.TheaterDefinition;
import com.movieticket.booking.seats.dto.BulkSeatCreateRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class MockSeatLayoutGenerator {

    private static final int SEATS_PER_ROW = 20;

    private final AtomicInteger largePremiumScreensCreated = new AtomicInteger(0);

    public void resetCounters() {
        largePremiumScreensCreated.set(0);
    }

    public BulkSeatCreateRequest buildLayout(TheaterDefinition theater, int screenNumber) {
        String capacitySeed = theater.key() + "-screen-" + screenNumber;
        if (theater.theaterType() == TheaterType.SINGLE_SCREEN) {
            return buildSingleScreenLayout(capacityFor(capacitySeed, 150, 250));
        }

        ScreenLayoutType layoutType = resolveMultiplexLayout(theater, screenNumber);
        return switch (layoutType) {
            case LARGE_PREMIUM -> buildPlatinumOnlyLayout(capacityFor(capacitySeed, 230, 250), new BigDecimal("750"));
            case SMALL_PREMIUM -> buildPlatinumOnlyLayout(capacityFor(capacitySeed, 30, 40), new BigDecimal("950"));
            case STANDARD -> buildStandardMultiplexLayout(capacityFor(capacitySeed, 150, 180));
        };
    }

    private ScreenLayoutType resolveMultiplexLayout(TheaterDefinition theater, int screenNumber) {
        if (Boolean.TRUE.equals(theater.largePremiumScreen())
                && screenNumber == 1
                && largePremiumScreensCreated.get() < 8) {
            largePremiumScreensCreated.incrementAndGet();
            return ScreenLayoutType.LARGE_PREMIUM;
        }
        if (Boolean.TRUE.equals(theater.smallPremiumScreen()) && screenNumber == 2) {
            return ScreenLayoutType.SMALL_PREMIUM;
        }
        return ScreenLayoutType.STANDARD;
    }

    private BulkSeatCreateRequest buildPlatinumOnlyLayout(int totalSeats, BigDecimal price) {
        BulkSeatCreateRequest request = new BulkSeatCreateRequest();
        request.setTotalSeats(totalSeats);
        request.setCategories(List.of(
                category(SeatType.PLATINUM, totalSeats, price, buildRowSpecs(totalSeats, 0))));
        return request;
    }

    private BulkSeatCreateRequest buildStandardMultiplexLayout(int totalSeats) {
        int platinumCount = Math.max(20, totalSeats / 8);
        int goldCount = Math.max(30, totalSeats / 4);
        int regularCount = totalSeats - platinumCount - goldCount;
        if (regularCount < 1) {
            regularCount = 1;
            goldCount = Math.max(1, totalSeats - platinumCount - regularCount);
            platinumCount = totalSeats - regularCount - goldCount;
        }

        BulkSeatCreateRequest request = new BulkSeatCreateRequest();
        request.setTotalSeats(totalSeats);

        int rowOffset = 0;
        List<BulkSeatCreateRequest.SeatCategorySpec> categories = new ArrayList<>();
        categories.add(category(SeatType.REGULAR, regularCount, new BigDecimal("180"),
                buildRowSpecs(regularCount, rowOffset)));
        rowOffset += rowsNeeded(regularCount);
        categories.add(category(SeatType.GOLD, goldCount, new BigDecimal("320"),
                buildRowSpecs(goldCount, rowOffset)));
        rowOffset += rowsNeeded(goldCount);
        categories.add(category(SeatType.PLATINUM, platinumCount, new BigDecimal("520"),
                buildRowSpecs(platinumCount, rowOffset)));
        request.setCategories(categories);
        return request;
    }

    private BulkSeatCreateRequest buildSingleScreenLayout(int totalSeats) {
        int goldCount = Math.max(40, totalSeats / 3);
        int regularCount = totalSeats - goldCount;

        BulkSeatCreateRequest request = new BulkSeatCreateRequest();
        request.setTotalSeats(totalSeats);
        int regularRows = rowsNeeded(regularCount);
        request.setCategories(List.of(
                category(SeatType.REGULAR, regularCount, new BigDecimal("200"), buildRowSpecs(regularCount, 0)),
                category(SeatType.GOLD, goldCount, new BigDecimal("350"), buildRowSpecs(goldCount, regularRows))));
        return request;
    }

    private BulkSeatCreateRequest.SeatCategorySpec category(SeatType type, int count, BigDecimal price,
                                                            List<String> rows) {
        BulkSeatCreateRequest.SeatCategorySpec spec = new BulkSeatCreateRequest.SeatCategorySpec();
        spec.setCategory(type);
        spec.setSeatCount(count);
        spec.setPrice(price);
        spec.setRows(rows);
        return spec;
    }

    static List<String> buildRowSpecs(int totalSeats, int startRowIndex) {
        List<String> rows = new ArrayList<>();
        int assigned = 0;
        int rowIndex = 0;
        while (assigned < totalSeats) {
            int count = Math.min(SEATS_PER_ROW, totalSeats - assigned);
            String row = String.valueOf((char) ('A' + startRowIndex + rowIndex)).toLowerCase();
            rows.add(count == 1 ? row + "1" : row + "1-" + row + count);
            assigned += count;
            rowIndex++;
        }
        return rows;
    }

    private int rowsNeeded(int seatCount) {
        return (seatCount + SEATS_PER_ROW - 1) / SEATS_PER_ROW;
    }

    private int capacityFor(String seed, int min, int max) {
        int span = max - min + 1;
        return min + Math.floorMod(seed.hashCode(), span);
    }

    private enum ScreenLayoutType {
        LARGE_PREMIUM,
        SMALL_PREMIUM,
        STANDARD
    }
}
