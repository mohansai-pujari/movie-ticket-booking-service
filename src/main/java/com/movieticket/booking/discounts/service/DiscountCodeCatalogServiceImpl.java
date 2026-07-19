package com.movieticket.booking.discounts.service;

import com.movieticket.booking.discounts.dao.DiscountCodeDao;
import com.movieticket.booking.discounts.dto.DiscountCouponCatalogResponse;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.mapper.DiscountCouponCatalogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DiscountCodeCatalogServiceImpl implements DiscountCodeCatalogService {

    private static final Logger log = LoggerFactory.getLogger(DiscountCodeCatalogServiceImpl.class);

    private final DiscountCodeDao discountCodeDao;
    private final DiscountCouponCatalogMapper catalogMapper;

    public DiscountCodeCatalogServiceImpl(DiscountCodeDao discountCodeDao,
                                            DiscountCouponCatalogMapper catalogMapper) {
        this.discountCodeDao = discountCodeDao;
        this.catalogMapper = catalogMapper;
    }

    @Override
    public List<DiscountCouponCatalogResponse> listCouponCatalog(Boolean active, Boolean currentlyValid) {
        LocalDateTime now = LocalDateTime.now();
        List<DiscountCouponCatalogResponse> results = discountCodeDao.findAll().stream()
                .filter(code -> active == null || code.isActive() == active)
                .map(catalogMapper::toCatalogResponse)
                .filter(entry -> currentlyValid == null || entry.isCurrentlyValid() == currentlyValid)
                .toList();
        log.debug("Discount coupon catalog active={} currentlyValid={} resultCount={}",
                active, currentlyValid, results.size());
        return results;
    }
}
