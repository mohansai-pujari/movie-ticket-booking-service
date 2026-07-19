package com.movieticket.booking.theaters.service;

import com.movieticket.booking.commonutil.util.CatalogCityValidator;
import com.movieticket.booking.theaters.dao.ScreenDao;
import com.movieticket.booking.theaters.dto.ScreenResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ScreenCatalogServiceImpl implements ScreenCatalogService {

    private static final Logger log = LoggerFactory.getLogger(ScreenCatalogServiceImpl.class);

    private final ScreenDao screenDao;
    private final ScreenResponseMapper screenResponseMapper;

    public ScreenCatalogServiceImpl(ScreenDao screenDao, ScreenResponseMapper screenResponseMapper) {
        this.screenDao = screenDao;
        this.screenResponseMapper = screenResponseMapper;
    }

    @Override
    public List<ScreenResponse> listScreens(String city, Long theaterId) {
        String normalizedCity = CatalogCityValidator.requireCity(city);
        List<ScreenResponse> results = screenDao.searchInCity(normalizedCity, theaterId).stream()
                .map(screenResponseMapper::toResponse)
                .toList();
        log.debug("Screen catalog search city={} theaterId={} resultCount={}",
                normalizedCity, theaterId, results.size());
        return results;
    }
}
