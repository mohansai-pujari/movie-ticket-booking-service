package com.movieticket.booking.discounts.service;

import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import com.movieticket.booking.discounts.strategy.DiscountTypeStrategyFactory;
import com.movieticket.booking.discounts.strategy.FlatMinTicketsStrategy;
import com.movieticket.booking.discounts.strategy.FlatOnTotalBillStrategy;
import com.movieticket.booking.discounts.strategy.FreeTicketsStrategy;
import com.movieticket.booking.discounts.strategy.PercentMinTicketsStrategy;
import com.movieticket.booking.discounts.strategy.PercentOnTicketStrategy;
import com.movieticket.booking.discounts.strategy.PercentOnTotalBillStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DiscountCodeServiceImpl discount types")
class DiscountCodeServiceImplTest {

    private DiscountCodeServiceImpl discountCodeService;

    @BeforeEach
    void setUp() {
        DiscountTypeStrategyFactory factory = new DiscountTypeStrategyFactory(List.of(
                new PercentOnTicketStrategy(),
                new FlatMinTicketsStrategy(),
                new PercentMinTicketsStrategy(),
                new FlatOnTotalBillStrategy(),
                new PercentOnTotalBillStrategy(),
                new FreeTicketsStrategy()));
        discountCodeService = new DiscountCodeServiceImpl(null, factory);
    }

    @Test
    @DisplayName("FLAT_MIN_TICKETS applies flat discount when ticket threshold met")
    void flatMinTickets() {
        DiscountCode code = code(DiscountType.FLAT_MIN_TICKETS, null, new BigDecimal("500"), 2, null, null);
        DiscountCalculationContext context = context(new BigDecimal("400.00"), List.of("200.00", "200.00"), 2);

        assertThat(discountCodeService.calculateDiscountAmount(context, code))
                .isEqualByComparingTo("400.00");
    }

    @Test
    @DisplayName("FLAT_MIN_TICKETS rejects when ticket count below minimum")
    void flatMinTicketsRejected() {
        DiscountCode code = code(DiscountType.FLAT_MIN_TICKETS, null, new BigDecimal("500"), 2, null, null);
        DiscountCalculationContext context = context(new BigDecimal("200.00"), List.of("200.00"), 1);

        assertThatThrownBy(() -> discountCodeService.calculateDiscountAmount(context, code))
                .isInstanceOf(InvalidDiscountCodeException.class);
    }

    @Test
    @DisplayName("FLAT_ON_TOTAL_BILL deducts flat amount when ticket subtotal threshold reached")
    void flatOnTotalBill() {
        DiscountCode code = code(DiscountType.FLAT_ON_TOTAL_BILL, null, new BigDecimal("100"), null,
                new BigDecimal("400"), null);
        DiscountCalculationContext context = context(new BigDecimal("400.00"), List.of("200.00", "200.00"), 2);

        assertThat(discountCodeService.calculateDiscountAmount(context, code))
                .isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("PERCENT_MIN_TICKETS applies percent when two or more tickets")
    void percentMinTickets() {
        DiscountCode code = code(DiscountType.PERCENT_MIN_TICKETS, new BigDecimal("10"), null, 2, null, null);
        DiscountCalculationContext context = context(new BigDecimal("400.00"), List.of("200.00", "200.00"), 2);

        assertThat(discountCodeService.calculateDiscountAmount(context, code))
                .isEqualByComparingTo("40.00");
    }

    @Test
    @DisplayName("PERCENT_ON_TOTAL_BILL applies percent on ticket subtotal when threshold met")
    void percentOnTotalBill() {
        DiscountCode code = code(DiscountType.PERCENT_ON_TOTAL_BILL, new BigDecimal("10"), null, null,
                new BigDecimal("400"), null);
        DiscountCalculationContext context = context(new BigDecimal("400.00"), List.of("200.00", "200.00"), 2);

        assertThat(discountCodeService.calculateDiscountAmount(context, code))
                .isEqualByComparingTo("40.00");
    }

    @Test
    @DisplayName("FREE_TICKETS waives two cheapest ticket prices")
    void freeTickets() {
        DiscountCode code = code(DiscountType.FREE_TICKETS, null, null, null, null, 2);
        DiscountCalculationContext context = context(new BigDecimal("700.00"),
                List.of("200.00", "300.00", "200.00"), 3);

        assertThat(discountCodeService.calculateDiscountAmount(context, code))
                .isEqualByComparingTo("400.00");
    }

    private DiscountCalculationContext context(BigDecimal ticketSubtotal, List<String> unitPrices, int ticketCount) {
        return new DiscountCalculationContext(
                ticketSubtotal,
                unitPrices.stream().map(BigDecimal::new).toList(),
                ticketCount);
    }

    private DiscountCode code(DiscountType type, BigDecimal percent, BigDecimal flat, Integer minTickets,
                              BigDecimal minBill, Integer freeTickets) {
        DiscountCode code = new DiscountCode();
        code.setCode("TEST");
        code.setDiscountType(type);
        code.setDiscountPercent(percent);
        code.setFlatAmount(flat);
        code.setMinTickets(minTickets);
        code.setMinBillAmount(minBill);
        code.setFreeTicketCount(freeTickets);
        code.setActive(true);
        return code;
    }
}
