package com.movieticket.booking.pricing.service;

import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.shows.entity.Show;

import java.util.List;

public interface PricingService {

    PriceBreakdown calculatePrice(Show show, Seat seat, String discountCode);

    PriceBreakdown calculatePrice(Show show, List<Seat> seats, String discountCode);

    /** Single-ticket preview for seat map (no discount code). */
    PriceBreakdown calculateSeatPreview(Show show, Seat seat);
}
