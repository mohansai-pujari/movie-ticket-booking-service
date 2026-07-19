package com.movieticket.booking.config;

import com.movieticket.booking.commonutil.constant.ApiTags;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI movieTicketBookingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Movie Ticket Booking Service API")
                        .description("""
                                REST API for movie ticket booking (v1).

                                **Recommended call order**
                                1. Ops health — `GET /actuator/health` (Spring Actuator; not `/v1/`, not in Swagger; no custom health module)
                                2. Movies — create/browse catalog
                                3. Theaters — create venue, screens, bulk seats
                                4. Shows — schedule showtimes, then **GET /shows/{id}/seats** for availability + pricing
                                5. Bookings — POST with `Idempotency-Key`, optional `discountCode`
                                6. Discounts — create coupons (admin setup, before or after bookings)
                                7. Mock seed — demo data (requires `app.mock.enabled=true`; disable in production)

                                Payment gateways: RAZORPAY, PAYTM, BHIM, STRIPE (mock).
                                Refunds return ticket + ticket GST only (convenience fee non-refundable).
                                """)
                        .version("1.0")
                        .contact(new Contact().name("Movie Ticket Booking Team")))
                .tags(List.of(
                        new Tag().name(ApiTags.MOVIES)
                                .description("Step 1 — Browse movie catalog"),
                        new Tag().name(ApiTags.THEATERS)
                                .description("Step 2 — Theaters, screens, seat layout, cancellation availability"),
                        new Tag().name(ApiTags.SHOWS)
                                .description("Step 3 — Showtimes and seat map with availability + pricing"),
                        new Tag().name(ApiTags.BOOKINGS)
                                .description("Step 4 — Book, pay, invoice, cancel/refund"),
                        new Tag().name(ApiTags.DISCOUNTS)
                                .description("Step 5 — Admin discount coupons for booking"),
                        new Tag().name(ApiTags.MOCK)
                                .description("Step 6 — Demo seed APIs (dev/local only; set app.mock.enabled=true)")));
    }
}
