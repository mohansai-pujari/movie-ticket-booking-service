package com.movieticket.booking.mock.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;
import com.movieticket.booking.bookings.service.BookingCancellationService;
import com.movieticket.booking.bookings.service.BookingService;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.invoice.service.InvoiceService;
import com.movieticket.booking.mock.dto.MockUserFlowResponse;
import com.movieticket.booking.mock.dto.MockUserFlowResponse.MockBookingOutcome;
import com.movieticket.booking.mock.loader.MockDataLoader;
import com.movieticket.booking.mock.model.MockDataModels.BookingScenario;
import com.movieticket.booking.mock.model.MockDataModels.UserBookingsFile;
import com.movieticket.booking.mock.registry.MockSeedRegistry;
import com.movieticket.booking.seats.dto.ShowSeatResponse;
import com.movieticket.booking.seats.service.ShowSeatService;
import com.movieticket.booking.theaters.dto.TheaterResponse;
import com.movieticket.booking.theaters.service.TheaterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MockUserFlowService {

    private static final Logger log = LoggerFactory.getLogger(MockUserFlowService.class);

    private final MockDataLoader mockDataLoader;
    private final MockSeedRegistry mockSeedRegistry;
    private final BookingService bookingService;
    private final BookingCancellationService bookingCancellationService;
    private final ShowSeatService showSeatService;
    private final TheaterService theaterService;
    private final InvoiceService invoiceService;

    public MockUserFlowService(MockDataLoader mockDataLoader,
                               MockSeedRegistry mockSeedRegistry,
                               BookingService bookingService,
                               BookingCancellationService bookingCancellationService,
                               ShowSeatService showSeatService,
                               TheaterService theaterService,
                               InvoiceService invoiceService) {
        this.mockDataLoader = mockDataLoader;
        this.mockSeedRegistry = mockSeedRegistry;
        this.bookingService = bookingService;
        this.bookingCancellationService = bookingCancellationService;
        this.showSeatService = showSeatService;
        this.theaterService = theaterService;
        this.invoiceService = invoiceService;
    }

    public MockUserFlowResponse seedUserFlows(boolean force) {
        if (!mockSeedRegistry.isAdminSeeded()) {
            throw new ValidationException("Run POST /v1/mock/admin-configs/seed before user-flow seed.");
        }
        if (mockSeedRegistry.isUserFlowSeeded() && !force) {
            throw new ValidationException("Mock user flows already seeded. Pass force=true to re-run.");
        }

        UserBookingsFile bookingsFile = mockDataLoader.load("user-flow/bookings.json", new TypeReference<>() {});
        List<MockBookingOutcome> outcomes = new ArrayList<>();
        int cancelled = 0;
        int paymentInvoices = 0;
        int refundInvoices = 0;

        for (BookingScenario scenario : bookingsFile.scenarios()) {
            MockBookingOutcome outcome = executeScenario(scenario);
            outcomes.add(outcome);
            if (outcome.getBookingId() != null) {
                mockSeedRegistry.addBookingId(outcome.getBookingId());
            }
            if (outcome.isCancelled()) {
                cancelled++;
                mockSeedRegistry.addCancelledBookingId(outcome.getBookingId());
            }
            if (StringUtils.hasText(outcome.getPaymentInvoiceNumber())) {
                paymentInvoices++;
            }
            if (StringUtils.hasText(outcome.getRefundInvoiceNumber())) {
                refundInvoices++;
            }
        }

        mockSeedRegistry.markUserFlowSeeded();

        MockUserFlowResponse response = new MockUserFlowResponse();
        response.setStatus("COMPLETED");
        response.setBookingsCreated(outcomes.stream().filter(o -> o.getBookingId() != null).toList().size());
        response.setBookingsCancelled(cancelled);
        response.setPaymentInvoicesAvailable(paymentInvoices);
        response.setRefundInvoicesAvailable(refundInvoices);
        response.setOutcomes(outcomes);
        log.info("Mock user flow seed completed bookings={} cancelled={} paymentInvoices={} refundInvoices={}",
                response.getBookingsCreated(), cancelled, paymentInvoices, refundInvoices);
        return response;
    }

    private MockBookingOutcome executeScenario(BookingScenario scenario) {
        MockBookingOutcome outcome = new MockBookingOutcome();
        outcome.setUserReference(scenario.userReference());
        outcome.setTheaterKey(scenario.theaterKey());
        outcome.setPaymentGateway(scenario.paymentGateway());
        outcome.setDiscountCode(scenario.discountCode());

        Long theaterId = mockSeedRegistry.getTheaterId(scenario.theaterKey());
        if (theaterId == null) {
            outcome.setNote("Theater key not found in seed registry");
            return outcome;
        }

        List<Long> showIds = mockSeedRegistry.getShowIds(scenario.theaterKey());
        if (showIds.isEmpty()) {
            outcome.setNote("No shows found for theater");
            return outcome;
        }

        int seatCount = scenario.seatCount() != null ? scenario.seatCount() : 1;
        Long showId = pickShowWithAvailability(showIds, scenario.seatType(), seatCount);
        if (showId == null) {
            outcome.setNote("No show with enough available seats for type " + scenario.seatType());
            return outcome;
        }

        List<Long> seatIds = pickSeatIds(showId, scenario.seatType(), seatCount);
        if (seatIds.size() < seatCount) {
            outcome.setNote("Insufficient available seats on showId=" + showId);
            return outcome;
        }

        try {
            BookingRequest request = new BookingRequest();
            request.setUserReference(scenario.userReference());
            request.setShowId(showId);
            request.setPaymentGateway(PaymentGateway.valueOf(scenario.paymentGateway()));
            if (seatIds.size() == 1) {
                request.setSeatId(seatIds.get(0));
            } else {
                request.setSeatIds(seatIds);
            }
            if (StringUtils.hasText(scenario.discountCode())) {
                request.setDiscountCode(scenario.discountCode());
            }

            BookingResponse booking = bookingService.createBooking(request,
                    "mock-seed-" + scenario.userReference() + "-" + UUID.randomUUID());
            outcome.setBookingId(booking.getBookingId());
            outcome.setShowId(showId);
            outcome.setTotalPrice(booking.getTotalPrice());

            InvoiceResponse paymentInvoice = invoiceService.getInvoice(
                    booking.getBookingId(), InvoiceType.PAYMENT, scenario.userReference());
            outcome.setPaymentInvoiceNumber(paymentInvoice.getInvoiceNumber());

            if (Boolean.TRUE.equals(scenario.cancel())) {
                TheaterResponse theater = theaterService.getTheater(theaterId);
                if (!theater.isCancellationEnabled()) {
                    outcome.setNote("Cancellation skipped: theater has cancellation disabled");
                } else {
                    CancelBookingResponse cancelResponse = bookingCancellationService.cancelBooking(
                            booking.getBookingId(), scenario.userReference());
                    outcome.setCancelled(true);
                    if (cancelResponse.getRefundInvoice() != null) {
                        outcome.setRefundInvoiceNumber(cancelResponse.getRefundInvoice().getInvoiceNumber());
                    }
                }
            }
        } catch (RuntimeException ex) {
            outcome.setNote("Booking failed: " + ex.getMessage());
            log.warn("Mock user flow scenario failed user={} theaterKey={}: {}",
                    scenario.userReference(), scenario.theaterKey(), ex.getMessage());
        }
        return outcome;
    }

    private Long pickShowWithAvailability(List<Long> showIds, String seatType, int seatCount) {
        for (Long showId : showIds) {
            if (countAvailableSeats(showId, seatType) >= seatCount) {
                return showId;
            }
        }
        return null;
    }

    private List<Long> pickSeatIds(Long showId, String seatType, int seatCount) {
        showSeatService.ensureInitialized(showId);
        return showSeatService.getSeatMap(showId).stream()
                .filter(seat -> seat.getStatus() == ShowSeatStatus.AVAILABLE)
                .filter(seat -> seatType.equalsIgnoreCase(seat.getSeatCategory()))
                .limit(seatCount)
                .map(ShowSeatResponse::getSeatId)
                .toList();
    }

    private long countAvailableSeats(Long showId, String seatType) {
        showSeatService.ensureInitialized(showId);
        return showSeatService.getSeatMap(showId).stream()
                .filter(seat -> seat.getStatus() == ShowSeatStatus.AVAILABLE)
                .filter(seat -> seatType.equalsIgnoreCase(seat.getSeatCategory()))
                .count();
    }
}
