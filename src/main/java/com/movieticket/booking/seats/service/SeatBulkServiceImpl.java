package com.movieticket.booking.seats.service;

import com.movieticket.booking.commonutil.exception.ResourceNotFoundException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.seats.dao.SeatDao;
import com.movieticket.booking.seats.dto.BulkSeatCreateRequest;
import com.movieticket.booking.seats.dto.BulkSeatCreateResponse;
import com.movieticket.booking.seats.entity.Seat;
import com.movieticket.booking.seats.util.SeatRowRangeParser;
import com.movieticket.booking.seats.util.SeatRowRangeParser.ParsedSeat;
import com.movieticket.booking.theaters.dao.ScreenDao;
import com.movieticket.booking.theaters.entity.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class SeatBulkServiceImpl implements SeatBulkService {

    private static final Logger log = LoggerFactory.getLogger(SeatBulkServiceImpl.class);

    private final ScreenDao screenDao;
    private final SeatDao seatDao;

    public SeatBulkServiceImpl(ScreenDao screenDao, SeatDao seatDao) {
        this.screenDao = screenDao;
        this.seatDao = seatDao;
    }

    @Override
    public BulkSeatCreateResponse createSeatsBulk(Long theaterId, Long screenId, BulkSeatCreateRequest request) {
        validateRequest(request);

        Screen screen = screenDao.findByIdAndTheater_Id(screenId, theaterId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Screen not found for theaterId=" + theaterId + " screenId=" + screenId));

        if (seatDao.countByScreen_Id(screenId) > 0) {
            throw new ValidationException("Seats already exist for screenId=" + screenId
                    + "; bulk create is allowed only on empty screens");
        }

        Map<String, SeatDraft> draftsByLabel = new LinkedHashMap<>();
        int declaredCategoryTotal = 0;

        for (BulkSeatCreateRequest.SeatCategorySpec category : request.getCategories()) {
            validateCategory(category);
            List<ParsedSeat> parsedSeats = category.getRows().stream()
                    .flatMap(rowSpec -> SeatRowRangeParser.parseSpecification(rowSpec).stream())
                    .toList();

            if (parsedSeats.size() != category.getSeatCount()) {
                throw new ValidationException(
                        "Category " + category.getCategory() + " seatCount=" + category.getSeatCount()
                                + " but rows expand to " + parsedSeats.size() + " seats");
            }

            declaredCategoryTotal += category.getSeatCount();
            for (ParsedSeat parsedSeat : parsedSeats) {
                String label = parsedSeat.label();
                if (draftsByLabel.containsKey(label)) {
                    throw new ValidationException("Duplicate seat in bulk request: " + label);
                }
                draftsByLabel.put(label, new SeatDraft(parsedSeat, category.getCategory(), category.getPrice()));
            }
        }

        if (declaredCategoryTotal != request.getTotalSeats()) {
            throw new ValidationException("totalSeats=" + request.getTotalSeats()
                    + " but categories sum to " + declaredCategoryTotal);
        }
        if (draftsByLabel.size() != request.getTotalSeats()) {
            throw new ValidationException("totalSeats=" + request.getTotalSeats()
                    + " but parsed unique seats=" + draftsByLabel.size());
        }

        Set<Seat> persisted = new HashSet<>();
        for (SeatDraft draft : draftsByLabel.values()) {
            Seat seat = new Seat();
            seat.setTheater(screen.getTheater());
            seat.setScreen(screen);
            seat.setRowLabel(draft.parsedSeat().rowLabel());
            seat.setSeatNumber(draft.parsedSeat().seatNumber());
            seat.setSeatType(draft.category());
            seat.setBasePrice(draft.price());
            persisted.add(seatDao.save(seat));
        }

        BulkSeatCreateResponse response = new BulkSeatCreateResponse();
        response.setTheaterId(theaterId);
        response.setScreenId(screenId);
        response.setSeatsCreated(persisted.size());
        response.setTotalSeats(request.getTotalSeats());
        log.debug("Bulk seats created theaterId={} screenId={} seatsCreated={}",
                theaterId, screenId, persisted.size());
        return response;
    }

    private void validateRequest(BulkSeatCreateRequest request) {
        if (request == null) {
            throw new ValidationException("Bulk seat request is required");
        }
        if (request.getTotalSeats() == null || request.getTotalSeats() < 1) {
            throw new ValidationException("totalSeats must be at least 1");
        }
        if (request.getCategories() == null || request.getCategories().isEmpty()) {
            throw new ValidationException("At least one seat category is required");
        }
    }

    private void validateCategory(BulkSeatCreateRequest.SeatCategorySpec category) {
        if (category.getCategory() == null) {
            throw new ValidationException("Each category must specify category (REGULAR, GOLD, PLATINUM)");
        }
        if (category.getSeatCount() == null || category.getSeatCount() < 1) {
            throw new ValidationException("Each category must have seatCount >= 1");
        }
        if (category.getPrice() == null || category.getPrice().signum() <= 0) {
            throw new ValidationException("Each category must have a positive price");
        }
        if (category.getRows() == null || category.getRows().isEmpty()) {
            throw new ValidationException("Each category must include row specifications");
        }
    }

    private record SeatDraft(ParsedSeat parsedSeat,
                             com.movieticket.booking.commonutil.enums.SeatType category,
                             BigDecimal price) {
    }
}
