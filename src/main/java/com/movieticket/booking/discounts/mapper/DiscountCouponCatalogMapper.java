package com.movieticket.booking.discounts.mapper;

import com.movieticket.booking.discounts.dto.DiscountCouponCatalogResponse;
import com.movieticket.booking.discounts.dto.DiscountCriteriaDetails;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.util.DiscountCriteriaFormatter;
import com.movieticket.booking.discounts.util.DiscountTypeMetadata;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DiscountCouponCatalogMapper {

    public DiscountCouponCatalogResponse toCatalogResponse(DiscountCode code) {
        DiscountCouponCatalogResponse response = new DiscountCouponCatalogResponse();
        response.setId(code.getId());
        response.setCode(code.getCode());
        response.setDescription(code.getDescription());
        response.setDiscountType(code.getDiscountType());
        response.setVoucherTypeLabel(DiscountTypeMetadata.label(code.getDiscountType()));
        response.setVoucherCategory(DiscountTypeMetadata.voucherCategory(code.getDiscountType()));
        response.setCriteria(DiscountCriteriaFormatter.resolveCriteria(code));
        response.setCriteriaDetails(buildCriteriaDetails(code));
        response.setBenefitSummary(DiscountTypeMetadata.benefitSummary(code));
        response.setDiscountPercent(code.getDiscountPercent());
        response.setFlatAmount(code.getFlatAmount());
        response.setMinTickets(code.getMinTickets());
        response.setMinBillAmount(code.getMinBillAmount());
        response.setFreeTicketCount(code.getFreeTicketCount());
        response.setActive(code.isActive());
        response.setCurrentlyValid(isCurrentlyValid(code, LocalDateTime.now()));
        response.setValidFrom(code.getValidFrom());
        response.setValidTo(code.getValidTo());
        return response;
    }

    private DiscountCriteriaDetails buildCriteriaDetails(DiscountCode code) {
        DiscountCriteriaDetails details = new DiscountCriteriaDetails();
        details.setMinTickets(code.getMinTickets());
        details.setMinBillAmount(code.getMinBillAmount());
        details.setDiscountPercent(code.getDiscountPercent());
        details.setFlatAmount(code.getFlatAmount());
        details.setFreeTicketCount(code.getFreeTicketCount());
        details.setAppliesToTicketSubtotalOnly(true);
        details.setConvenienceFeeExcluded(true);
        return details;
    }

    static boolean isCurrentlyValid(DiscountCode code, LocalDateTime now) {
        if (!code.isActive()) {
            return false;
        }
        if (code.getValidFrom() != null && now.isBefore(code.getValidFrom())) {
            return false;
        }
        if (code.getValidTo() != null && now.isAfter(code.getValidTo())) {
            return false;
        }
        return true;
    }
}
