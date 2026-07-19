package com.movieticket.booking.discounts.service;

import com.movieticket.booking.discounts.dto.DiscountCouponCatalogResponse;

import java.util.List;

public interface DiscountCodeCatalogService {

    List<DiscountCouponCatalogResponse> listCouponCatalog(Boolean active, Boolean currentlyValid);
}
