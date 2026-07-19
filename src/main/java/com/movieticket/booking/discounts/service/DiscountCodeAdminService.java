package com.movieticket.booking.discounts.service;

import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.dto.DiscountCodeResponse;

import java.util.List;

public interface DiscountCodeAdminService {

    DiscountCodeResponse createDiscountCode(DiscountCodeCreateRequest request);

    List<DiscountCodeResponse> listDiscountCodes(Boolean active, String code);
}
