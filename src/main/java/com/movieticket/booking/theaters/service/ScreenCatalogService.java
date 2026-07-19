package com.movieticket.booking.theaters.service;

import com.movieticket.booking.theaters.dto.ScreenResponse;

import java.util.List;

public interface ScreenCatalogService {

    List<ScreenResponse> listScreens(String city, Long theaterId);
}
