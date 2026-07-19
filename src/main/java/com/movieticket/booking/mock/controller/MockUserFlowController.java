package com.movieticket.booking.mock.controller;

import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.mock.config.MockCreationProperties;
import com.movieticket.booking.mock.dto.MockUserFlowResponse;
import com.movieticket.booking.mock.service.MockUserFlowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.API_MOCK_USER_FLOWS)
@Tag(name = ApiTags.MOCK, description = "Demo user-flow seed — bookings, cancels, invoices (dev only)")
public class MockUserFlowController {

    private final MockCreationProperties mockCreationProperties;
    private final MockUserFlowService mockUserFlowService;

    public MockUserFlowController(MockCreationProperties mockCreationProperties,
                                  MockUserFlowService mockUserFlowService) {
        this.mockCreationProperties = mockCreationProperties;
        this.mockUserFlowService = mockUserFlowService;
    }

    @PostMapping("/seed")
    @Operation(summary = "Seed user booking flows",
            description = """
                    Creates sample bookings, cancellations, payments, and invoices from `mock-creations/user-flow/bookings.json`.
                    **Run admin seed first** (`POST /v1/mock/admin-configs/seed`).
                    Requires **`app.mock.enabled=true`**.
                    """)
    @ApiResponse(responseCode = "201", description = "User flows seeded",
            content = @Content(schema = @Schema(implementation = MockUserFlowResponse.class)))
    @ApiResponse(responseCode = "400", description = "Mock disabled, admin seed missing, or validation error")
    public ResponseEntity<MockUserFlowResponse> seedUserFlows(
            @Parameter(description = "When true, resets user-flow registry before seeding")
            @RequestParam(defaultValue = "false") boolean force) {
        if (!mockCreationProperties.isEnabled()) {
            throw new ValidationException("Mock seed APIs are disabled. Set app.mock.enabled=true");
        }
        MockUserFlowResponse response = mockUserFlowService.seedUserFlows(force);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
