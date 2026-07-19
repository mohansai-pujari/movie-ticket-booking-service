package com.movieticket.booking.pricing.service;

import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.service.DiscountCodeService;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.pricing.pipeline.PricingCalculationContext;
import com.movieticket.booking.pricing.pipeline.PricingPipeline;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PricingServiceImpl implements PricingService {

    private final DiscountCodeService discountCodeService;
    private final PricingPipeline pricingPipeline;

    public PricingServiceImpl(DiscountCodeService discountCodeService, PricingPipeline pricingPipeline) {
        this.discountCodeService = discountCodeService;
        this.pricingPipeline = pricingPipeline;
    }

    @Override
    public PriceBreakdown calculatePrice(Show show, Seat seat, String discountCodeValue) {
        return calculatePrice(show, List.of(seat), discountCodeValue);
    }

    @Override
    public PriceBreakdown calculateSeatPreview(Show show, Seat seat) {
        PricingCalculationContext context = new PricingCalculationContext(show, List.of(seat), null, false);
        return pricingPipeline.execute(context);
    }

    @Override
    public PriceBreakdown calculatePrice(Show show, List<Seat> seats, String discountCodeValue) {
        DiscountCode discountCode = discountCodeService.resolveActiveCode(discountCodeValue);
        PricingCalculationContext context = new PricingCalculationContext(show, seats, discountCode, true);
        return pricingPipeline.execute(context);
    }
}
