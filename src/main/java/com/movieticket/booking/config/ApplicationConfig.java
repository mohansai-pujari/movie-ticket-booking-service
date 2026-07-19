package com.movieticket.booking.config;

import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.mock.config.MockCreationProperties;
import com.movieticket.booking.pricing.config.PricingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({BookingProperties.class, PricingProperties.class, MockCreationProperties.class})
@EnableScheduling
public class ApplicationConfig {
}
