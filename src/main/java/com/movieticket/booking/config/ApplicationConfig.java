package com.movieticket.booking.config;

import com.movieticket.booking.bookings.config.BookingProperties;
import com.movieticket.booking.mock.config.MockCreationProperties;
import com.movieticket.booking.pricing.config.PricingProperties;
import com.movieticket.booking.shows.config.ShowSchedulingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableConfigurationProperties({
        BookingProperties.class,
        PricingProperties.class,
        MockCreationProperties.class,
        ShowSchedulingProperties.class
})
@EnableScheduling
public class ApplicationConfig {
}
