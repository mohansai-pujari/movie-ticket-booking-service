package com.movieticket.booking.discounts.controller;

import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.discounts.dto.DiscountCouponCatalogResponse;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.dto.DiscountCodeResponse;
import com.movieticket.booking.discounts.service.DiscountCodeAdminService;
import com.movieticket.booking.discounts.service.DiscountCodeCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_DISCOUNT_CODES)
@Tag(name = ApiTags.DISCOUNTS, description = "Admin — create and list discount coupons")
public class DiscountCodeController {

    private final DiscountCodeAdminService discountCodeAdminService;
    private final DiscountCodeCatalogService discountCodeCatalogService;

    public DiscountCodeController(DiscountCodeAdminService discountCodeAdminService,
                                  DiscountCodeCatalogService discountCodeCatalogService) {
        this.discountCodeAdminService = discountCodeAdminService;
        this.discountCodeCatalogService = discountCodeCatalogService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create discount coupon",
            description = "Creates a discount code for use at booking (`discountCode` on POST /bookings). Code is stored uppercase.")
    public DiscountCodeResponse createDiscountCode(@RequestBody DiscountCodeCreateRequest request) {
        return discountCodeAdminService.createDiscountCode(request);
    }

    @GetMapping
    @Operation(summary = "List discount coupons (admin)",
            description = "Returns configured discount codes. Optional filters: active, code.")
    public List<DiscountCodeResponse> listDiscountCodes(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String code) {
        return discountCodeAdminService.listDiscountCodes(active, code);
    }

    @GetMapping("/catalog")
    @Operation(summary = "Browse discount coupon catalog",
            description = "Returns all coupons with description, voucher type, criteria, benefit summary, "
                    + "validity flags, and structured eligibility details for client display.")
    public List<DiscountCouponCatalogResponse> listCouponCatalog(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean currentlyValid) {
        return discountCodeCatalogService.listCouponCatalog(active, currentlyValid);
    }
}
