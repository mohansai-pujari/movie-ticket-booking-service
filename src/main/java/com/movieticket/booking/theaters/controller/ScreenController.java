package com.movieticket.booking.theaters.controller;

import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.theaters.dto.ScreenResponse;
import com.movieticket.booking.theaters.service.ScreenCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_SCREENS)
@Tag(name = ApiTags.THEATERS, description = "Step 3 — Theaters, screens, bulk seat setup (create + browse)")
public class ScreenController {

    private final ScreenCatalogService screenCatalogService;

    public ScreenController(ScreenCatalogService screenCatalogService) {
        this.screenCatalogService = screenCatalogService;
    }

    @GetMapping
    @Operation(summary = "List screens in city",
            description = """
                    Returns screens in the given **city** (required). Optionally filter by theaterId.
                    For showtimes on a screen use `GET /v1/shows?city=&screenId=&date=`.
                    """)
    public List<ScreenResponse> listScreens(
            @Parameter(description = "City name (required)", required = true) @RequestParam String city,
            @Parameter(description = "Filter by theater id") @RequestParam(required = false) Long theaterId) {
        return screenCatalogService.listScreens(city, theaterId);
    }
}
