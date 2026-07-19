package com.movieticket.booking.commonutil.util;

import com.movieticket.booking.commonutil.exception.ValidationException;
import org.springframework.util.StringUtils;

public final class CatalogCityValidator {

    private CatalogCityValidator() {
    }

    public static String requireCity(String city) {
        if (!StringUtils.hasText(city)) {
            throw new ValidationException("city query parameter is required");
        }
        return city.trim();
    }

    public static void assertTheaterInCity(String theaterCity, String requestedCity) {
        if (theaterCity == null || !theaterCity.equalsIgnoreCase(requireCity(requestedCity))) {
            throw new ValidationException("Theater is not in city=" + requestedCity.trim());
        }
    }
}
