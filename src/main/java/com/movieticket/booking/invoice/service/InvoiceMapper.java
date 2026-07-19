package com.movieticket.booking.invoice.service;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.pricing.dto.PriceBreakdown;
import com.movieticket.booking.invoice.entity.Invoice;

import org.springframework.stereotype.Component;

import com.movieticket.booking.commonutil.util.ShowTimeUtil;

@Component
public class InvoiceMapper {

    InvoiceResponse toResponse(Invoice invoice) {
        InvoiceResponse response = new InvoiceResponse();
        response.setInvoiceId(invoice.getId());
        response.setInvoiceNumber(invoice.getInvoiceNumber());
        response.setType(invoice.getType());
        response.setIssuedAt(invoice.getCreatedAt());
        response.setBookingId(invoice.getBooking().getId());
        response.setUserReference(invoice.getUserReference());
        response.setMovieTitle(invoice.getMovieTitle());
        response.setTheaterName(invoice.getTheaterName());
        response.setTheaterLocation(invoice.getTheaterLocation());
        response.setShowStartTime(invoice.getShowStartTime());
        response.setShowEndTime(ShowTimeUtil.showEndTime(
                invoice.getShowStartTime(), invoice.getMovieDurationMinutes()));
        response.setSeatLabel(invoice.getSeatLabel());
        response.setPricingTier(invoice.getPricingTier());
        response.setPricing(buildPricing(invoice));
        response.setTotalAmount(invoice.getTotalAmount());
        response.setRefundableAmount(invoice.getRefundableAmount());
        response.setPaymentGateway(invoice.getPaymentGateway());
        response.setGatewayTxnId(invoice.getGatewayTxnId());
        response.setRefundGatewayTxnId(invoice.getRefundGatewayTxnId());
        return response;
    }

    private PriceBreakdown buildPricing(Invoice invoice) {
        PriceBreakdown pricing = new PriceBreakdown();
        pricing.setBaseShowPrice(invoice.getBaseShowPrice());
        pricing.setTier(invoice.getPricingTier());
        pricing.setWeekendSurgeApplied(invoice.isWeekendSurgeApplied());
        pricing.setTicketPriceBeforeDiscount(invoice.getTicketPriceBeforeDiscount());
        pricing.setDiscountCode(invoice.getDiscountCode());
        pricing.setDiscountAmount(invoice.getDiscountAmount());
        pricing.setTicketPriceAfterDiscount(invoice.getTicketPriceAfterDiscount());
        pricing.setConvenienceFee(invoice.getConvenienceFee());
        pricing.setGstOnTicket(invoice.getGstOnTicket());
        pricing.setGstOnConvenienceFee(invoice.getGstOnConvenienceFee());
        pricing.setTotalPrice(invoice.getTotalAmount());
        return pricing;
    }
}
