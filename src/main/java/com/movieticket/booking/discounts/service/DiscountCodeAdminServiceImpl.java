package com.movieticket.booking.discounts.service;

import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.discounts.dao.DiscountCodeDao;
import com.movieticket.booking.discounts.dto.DiscountCodeCreateRequest;
import com.movieticket.booking.discounts.dto.DiscountCodeResponse;
import com.movieticket.booking.discounts.entity.DiscountCode;
import com.movieticket.booking.discounts.strategy.DiscountTypeStrategyFactory;
import com.movieticket.booking.discounts.util.DiscountCriteriaFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Transactional
public class DiscountCodeAdminServiceImpl implements DiscountCodeAdminService {

    private static final Logger log = LoggerFactory.getLogger(DiscountCodeAdminServiceImpl.class);

    private final DiscountCodeDao discountCodeDao;
    private final DiscountTypeStrategyFactory discountTypeStrategyFactory;

    public DiscountCodeAdminServiceImpl(DiscountCodeDao discountCodeDao,
                                          DiscountTypeStrategyFactory discountTypeStrategyFactory) {
        this.discountCodeDao = discountCodeDao;
        this.discountTypeStrategyFactory = discountTypeStrategyFactory;
    }

    @Override
    public DiscountCodeResponse createDiscountCode(DiscountCodeCreateRequest request) {
        validateCreateRequest(request);

        String normalizedCode = request.getCode().trim().toUpperCase();
        if (discountCodeDao.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ValidationException("Discount code already exists: " + normalizedCode);
        }

        DiscountCode discountCode = new DiscountCode();
        discountCode.setCode(normalizedCode);
        discountCode.setDiscountType(request.getDiscountType());
        discountCode.setDiscountPercent(request.getDiscountPercent());
        discountCode.setFlatAmount(request.getFlatAmount());
        discountCode.setMinTickets(request.getMinTickets());
        discountCode.setMinBillAmount(request.getMinBillAmount());
        discountCode.setFreeTicketCount(request.getFreeTicketCount());
        discountCode.setActive(request.getActive() == null || request.getActive());
        discountCode.setValidFrom(request.getValidFrom());
        discountCode.setValidTo(request.getValidTo());
        discountCode.setDescription(request.getDescription());
        discountCode.setCriteria(resolveCriteriaOnCreate(request, discountCode));

        DiscountCode saved = discountCodeDao.save(discountCode);
        log.debug("Discount code created id={} code={} type={}", saved.getId(), saved.getCode(), saved.getDiscountType());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiscountCodeResponse> listDiscountCodes(Boolean active, String code) {
        List<DiscountCodeResponse> results = discountCodeDao.findAll().stream()
                .filter(entry -> active == null || entry.isActive() == active)
                .filter(entry -> code == null || entry.getCode().equalsIgnoreCase(code.trim()))
                .map(this::toResponse)
                .toList();
        log.debug("Discount code list active={} codeFilter={} resultCount={}", active, code, results.size());
        return results;
    }

    private void validateCreateRequest(DiscountCodeCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Discount code request body is required");
        }
        if (!StringUtils.hasText(request.getCode())) {
            throw new ValidationException("Discount code is required");
        }
        if (request.getDiscountType() == null) {
            throw new ValidationException("Discount type is required");
        }
        if (request.getValidFrom() != null && request.getValidTo() != null
                && request.getValidTo().isBefore(request.getValidFrom())) {
            throw new ValidationException("validTo must be after validFrom");
        }
        discountTypeStrategyFactory.getStrategy(request.getDiscountType()).validateCreateRequest(request);
    }

    private DiscountCodeResponse toResponse(DiscountCode discountCode) {
        DiscountCodeResponse response = new DiscountCodeResponse();
        response.setId(discountCode.getId());
        response.setCode(discountCode.getCode());
        response.setDiscountType(discountCode.getDiscountType());
        response.setDiscountPercent(discountCode.getDiscountPercent());
        response.setFlatAmount(discountCode.getFlatAmount());
        response.setMinTickets(discountCode.getMinTickets());
        response.setMinBillAmount(discountCode.getMinBillAmount());
        response.setFreeTicketCount(discountCode.getFreeTicketCount());
        response.setActive(discountCode.isActive());
        response.setValidFrom(discountCode.getValidFrom());
        response.setValidTo(discountCode.getValidTo());
        response.setDescription(discountCode.getDescription());
        response.setCriteria(DiscountCriteriaFormatter.resolveCriteria(discountCode));
        return response;
    }

    private String resolveCriteriaOnCreate(DiscountCodeCreateRequest request, DiscountCode discountCode) {
        if (StringUtils.hasText(request.getCriteria())) {
            return request.getCriteria().trim();
        }
        return DiscountCriteriaFormatter.buildCriteria(discountCode);
    }
}
