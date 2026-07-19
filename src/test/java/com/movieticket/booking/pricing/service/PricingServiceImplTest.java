package com.movieticket.booking.pricing.service;

import com.movieticket.booking.discounts.service.DiscountCodeService;
import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.pricing.pipeline.PricingPipeline;
import com.movieticket.booking.pricing.pipeline.step.ConvenienceFeePipelineStep;
import com.movieticket.booking.pricing.pipeline.step.DiscountPipelineStep;
import com.movieticket.booking.pricing.pipeline.step.GstPipelineStep;
import com.movieticket.booking.pricing.pipeline.step.TicketSubtotalPipelineStep;
import com.movieticket.booking.pricing.pipeline.step.TotalPricePipelineStep;
import com.movieticket.booking.pricing.rule.PricingTierResolver;
import com.movieticket.booking.pricing.rule.SeatTicketPriceCalculator;
import com.movieticket.booking.pricing.rule.WeekendSurgePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.movies.entity.Movie;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.theaters.entity.Screen;
import com.movieticket.booking.theaters.entity.Theater;
import com.movieticket.booking.commonutil.enums.DiscountType;
import com.movieticket.booking.commonutil.enums.PricingTier;
import com.movieticket.booking.commonutil.enums.SeatType;
import com.movieticket.booking.commonutil.exception.InvalidDiscountCodeException;
import com.movieticket.booking.discounts.service.DiscountCalculationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceImplTest {

    @Mock
    private DiscountCodeService discountCodeService;

    private PricingServiceImpl pricingService;
    private Show show;
    private Seat seat;
    private Theater theater;
    private Screen screen;

    @BeforeEach
    void setUp() {
        PricingProperties properties = new PricingProperties();
        WeekendSurgePolicy weekendSurgePolicy = new WeekendSurgePolicy();
        PricingTierResolver tierResolver = new PricingTierResolver();
        SeatTicketPriceCalculator seatTicketPriceCalculator = new SeatTicketPriceCalculator();
        PricingPipeline pricingPipeline = new PricingPipeline(List.of(
                new TicketSubtotalPipelineStep(properties, weekendSurgePolicy, seatTicketPriceCalculator, tierResolver),
                new DiscountPipelineStep(discountCodeService),
                new ConvenienceFeePipelineStep(properties),
                new GstPipelineStep(properties),
                new TotalPricePipelineStep()));

        pricingService = new PricingServiceImpl(discountCodeService, pricingPipeline);

        Movie movie = new Movie();
        movie.setTitle("Pricing Movie");

        theater = new Theater();
        theater.setName("Pricing Theater");
        theater.setDynamicPricingEnabled(false);

        screen = new Screen();
        screen.setTheater(theater);
        screen.setName("Screen 1");
        screen.setScreenNumber(1);

        show = new Show();
        show.setMovie(movie);
        show.setTheater(theater);
        show.setScreen(screen);
        show.setPrice(new BigDecimal("200.00"));
        show.setStartTime(LocalDateTime.of(2026, 7, 18, 18, 0));

        seat = new Seat();
        seat.setTheater(theater);
        seat.setScreen(screen);
        seat.setRowLabel("A");
        seat.setSeatNumber(1);
        seat.setSeatType(SeatType.REGULAR);
        seat.setBasePrice(new BigDecimal("200.00"));
    }

    private void stubNoDiscount() {
        when(discountCodeService.resolveActiveCode(null)).thenReturn(null);
        when(discountCodeService.calculateDiscountAmount(any(DiscountCalculationContext.class), eq(null)))
                .thenReturn(new BigDecimal("0.00"));
    }

    @Test
    @DisplayName("Regular seat uses base price with convenience fee and GST")
    void regularTierPricing() {
        stubNoDiscount();
        PriceBreakdown breakdown = pricingService.calculatePrice(show, seat, null);

        assertThat(breakdown.getTier()).isEqualTo(PricingTier.REGULAR);
        assertThat(breakdown.getTicketCount()).isEqualTo(1);
        assertThat(breakdown.getTicketPriceAfterDiscount()).isEqualByComparingTo("200.00");
        assertThat(breakdown.getConvenienceFee()).isEqualByComparingTo("18.50");
        assertThat(breakdown.getGstOnTicket()).isEqualByComparingTo("36.00");
        assertThat(breakdown.getGstOnConvenienceFee()).isEqualByComparingTo("3.33");
        assertThat(breakdown.getTotalPrice()).isEqualByComparingTo("257.83");
        assertThat(breakdown.isWeekendSurgeApplied()).isFalse();
    }

    @Test
    @DisplayName("Gold seat uses stored base price")
    void goldTierPricing() {
        stubNoDiscount();
        seat.setSeatType(SeatType.GOLD);
        seat.setBasePrice(new BigDecimal("300.00"));

        PriceBreakdown breakdown = pricingService.calculatePrice(show, seat, null);

        assertThat(breakdown.getTier()).isEqualTo(PricingTier.GOLD);
        assertThat(breakdown.getTicketPriceAfterDiscount()).isEqualByComparingTo("300.00");
        assertThat(breakdown.getTotalPrice()).isEqualByComparingTo("375.83");
    }

    @Test
    @DisplayName("Weekend surge applies to gold seats when dynamic pricing enabled")
    void weekendSurgeWhenDynamicPricingEnabled() {
        stubNoDiscount();
        theater.setDynamicPricingEnabled(true);
        seat.setSeatType(SeatType.GOLD);
        seat.setBasePrice(new BigDecimal("200.00"));

        PriceBreakdown breakdown = pricingService.calculatePrice(show, seat, null);

        assertThat(breakdown.isWeekendSurgeApplied()).isTrue();
        assertThat(breakdown.getTicketPriceBeforeDiscount()).isEqualByComparingTo("300.00");
        assertThat(breakdown.getTotalPrice()).isEqualByComparingTo("375.83");
    }

    @Test
    @DisplayName("Weekend surge does not apply to regular seats")
    void weekendSurgeSkippedForRegularSeat() {
        stubNoDiscount();
        theater.setDynamicPricingEnabled(true);

        PriceBreakdown breakdown = pricingService.calculatePrice(show, seat, null);

        assertThat(breakdown.isWeekendSurgeApplied()).isFalse();
        assertThat(breakdown.getTicketPriceBeforeDiscount()).isEqualByComparingTo("200.00");
    }

    @Test
    @DisplayName("Discount code reduces ticket price before fees and GST")
    void discountCodeApplied() {
        DiscountCode code = new DiscountCode();
        code.setCode("SAVE10");
        code.setDiscountType(DiscountType.PERCENT_ON_TICKET);
        code.setDiscountPercent(new BigDecimal("10"));

        when(discountCodeService.resolveActiveCode("SAVE10")).thenReturn(code);
        when(discountCodeService.calculateDiscountAmount(any(DiscountCalculationContext.class), eq(code)))
                .thenReturn(new BigDecimal("20.00"));

        PriceBreakdown breakdown = pricingService.calculatePrice(show, seat, "SAVE10");

        assertThat(breakdown.getDiscountCode()).isEqualTo("SAVE10");
        assertThat(breakdown.getDiscountType()).isEqualTo(DiscountType.PERCENT_ON_TICKET);
        assertThat(breakdown.getDiscountAmount()).isEqualByComparingTo("20.00");
        assertThat(breakdown.getTicketPriceAfterDiscount()).isEqualByComparingTo("180.00");
        assertThat(breakdown.getGstOnTicket()).isEqualByComparingTo("32.40");
        assertThat(breakdown.getTotalPrice()).isEqualByComparingTo("234.23");
    }

    @Test
    @DisplayName("Invalid discount code propagates domain exception")
    void invalidDiscountCode() {
        when(discountCodeService.resolveActiveCode("BAD")).thenThrow(
                new InvalidDiscountCodeException("Discount code is invalid or not found: BAD"));

        assertThatThrownBy(() -> pricingService.calculatePrice(show, seat, "BAD"))
                .isInstanceOf(InvalidDiscountCodeException.class);
    }
}
