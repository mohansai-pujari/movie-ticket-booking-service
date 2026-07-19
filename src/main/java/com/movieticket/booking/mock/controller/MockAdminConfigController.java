package com.movieticket.booking.mock.controller;

import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.mock.config.MockCreationProperties;
import com.movieticket.booking.mock.dto.MockAdminSeedResponse;
import com.movieticket.booking.mock.registry.MockSeedRegistry;
import com.movieticket.booking.mock.service.MockAdminConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(ApiConstants.API_MOCK_ADMIN_CONFIGS)
@Tag(name = ApiTags.MOCK, description = "Demo catalog seed — theaters, movies, shows, coupons (dev only)")
public class MockAdminConfigController {

    private final MockCreationProperties mockCreationProperties;
    private final MockAdminConfigService mockAdminConfigService;
    private final MockSeedRegistry mockSeedRegistry;

    public MockAdminConfigController(MockCreationProperties mockCreationProperties,
                                     MockAdminConfigService mockAdminConfigService,
                                     MockSeedRegistry mockSeedRegistry) {
        this.mockCreationProperties = mockCreationProperties;
        this.mockAdminConfigService = mockAdminConfigService;
        this.mockSeedRegistry = mockSeedRegistry;
    }

    @PostMapping("/seed")
    @Operation(summary = "Seed admin catalog",
            description = """
                    Loads movies, theaters, screens, seats, shows, and discount codes from `mock-creations/` JSON.
                    Show schedules include multi-movie same-day slots and Sat/Sun surge test times.
                    Requires **`app.mock.enabled=true`**. Use a fresh DB on first run to avoid duplicates.
                    """)
    @ApiResponse(responseCode = "201", description = "Seed completed",
            content = @Content(schema = @Schema(implementation = MockAdminSeedResponse.class)))
    @ApiResponse(responseCode = "400", description = "Mock disabled or validation error")
    public ResponseEntity<MockAdminSeedResponse> seedAdminConfigs(
            @Parameter(description = "When true, resets in-memory seed registry before seeding")
            @RequestParam(defaultValue = "false") boolean force) {
        ensureEnabled();
        MockAdminSeedResponse response = mockAdminConfigService.seedAdminConfigs(force);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/status")
    @Operation(summary = "Mock seed status",
            description = "Returns in-memory registry counts (movies, theaters, shows, bookings). Requires **`app.mock.enabled=true`**.")
    @ApiResponse(responseCode = "200", description = "Status map with seed counts")
    @ApiResponse(responseCode = "400", description = "Mock disabled")
    public Map<String, Object> status() {
        ensureEnabled();
        return Map.of(
                "adminSeeded", mockSeedRegistry.isAdminSeeded(),
                "userFlowSeeded", mockSeedRegistry.isUserFlowSeeded(),
                "movies", mockSeedRegistry.getMovieIds().size(),
                "theaters", mockSeedRegistry.getTheaterIdsByKey().size(),
                "shows", mockSeedRegistry.getShowCount(),
                "bookings", mockSeedRegistry.getBookingIds().size(),
                "cancelledBookings", mockSeedRegistry.getCancelledBookingIds().size());
    }

    private void ensureEnabled() {
        if (!mockCreationProperties.isEnabled()) {
            throw new ValidationException("Mock seed APIs are disabled. Set app.mock.enabled=true");
        }
    }
}
