package com.movieticket.booking.bookings.service;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.bookings.entity.Booking;

public final class BookingPricingMapper {

    private BookingPricingMapper() {
    }

    public static void applyPriceBreakdown(Booking booking, PriceBreakdown breakdown) {
        booking.setTotalPrice(breakdown.getTotalPrice());
        booking.setTicketPriceBeforeDiscount(breakdown.getTicketPriceBeforeDiscount());
        booking.setTicketPriceAfterDiscount(breakdown.getTicketPriceAfterDiscount());
        booking.setConvenienceFee(breakdown.getConvenienceFee());
        booking.setGstOnTicket(breakdown.getGstOnTicket());
        booking.setGstOnConvenienceFee(breakdown.getGstOnConvenienceFee());
        booking.setDiscountAmount(breakdown.getDiscountAmount());
        booking.setDiscountCode(breakdown.getDiscountCode());
        booking.setDiscountType(breakdown.getDiscountType());
        booking.setPricingTier(breakdown.getTier());
        booking.setWeekendSurgeApplied(breakdown.isWeekendSurgeApplied());
        booking.setTicketCount(breakdown.getTicketCount() != null ? breakdown.getTicketCount() : 1);
    }

    public static PriceBreakdown toPriceBreakdown(Booking booking) {
        PriceBreakdown breakdown = new PriceBreakdown();
        breakdown.setBaseShowPrice(booking.getShow().getPrice());
        breakdown.setTier(booking.getPricingTier());
        breakdown.setWeekendSurgeApplied(booking.isWeekendSurgeApplied());
        breakdown.setTicketCount(booking.getTicketCount());
        breakdown.setTicketPriceBeforeDiscount(booking.getTicketPriceBeforeDiscount());
        breakdown.setTicketPriceAfterDiscount(booking.getTicketPriceAfterDiscount());
        breakdown.setDiscountCode(booking.getDiscountCode());
        breakdown.setDiscountType(booking.getDiscountType());
        breakdown.setDiscountAmount(booking.getDiscountAmount());
        breakdown.setConvenienceFee(booking.getConvenienceFee());
        breakdown.setGstOnTicket(booking.getGstOnTicket());
        breakdown.setGstOnConvenienceFee(booking.getGstOnConvenienceFee());
        breakdown.setTotalPrice(booking.getTotalPrice());
        return breakdown;
    }
}
