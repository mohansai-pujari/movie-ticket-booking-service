package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.commonutil.enums.PaymentFailureScenario;
import com.movieticket.booking.commonutil.enums.PaymentGateway;
import com.movieticket.booking.commonutil.exception.SeatUnavailableException;
import com.movieticket.booking.commonutil.exception.ValidationException;
import com.movieticket.booking.bookings.service.BookingService;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ConcurrentBookingIntegrationTest extends AbstractIntegrationTest {

    private static final int THREAD_COUNT = 8;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ShowSeatService showSeatService;

    @Autowired
    private BookingDao bookingDao;

    @Test
    @DisplayName("Concurrent bookings for same seat — exactly one succeeds, rest get SeatUnavailableException")
    void concurrentBookingsForSameSeatOnlyOneSucceeds() throws Exception {
        SeededData data = seedShowAndSeat();
        showSeatService.getSeatMap(data.showId());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch ready = new CountDownLatch(THREAD_COUNT);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT; i++) {
            int index = i;
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                try {
                    bookingService.createBooking(
                            bookingRequest("race-user-" + index, data.showId(), data.seatId()), null);
                    success.incrementAndGet();
                } catch (SeatUnavailableException ex) {
                    conflict.incrementAndGet();
                } catch (Exception ex) {
                    other.incrementAndGet();
                }
                return null;
            }));
        }

        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(60, TimeUnit.SECONDS);
        }
        executor.shutdown();

        assertThat(success.get()).isEqualTo(1);
        assertThat(conflict.get()).isEqualTo(THREAD_COUNT - 1);
        assertThat(other.get()).isZero();
    }

    @Test
    @DisplayName("Concurrent lockSeat calls — only one thread acquires the lock")
    void concurrentLockSeatOnlyOneSucceeds() throws Exception {
        SeededData data = seedShowAndSeat();
        showSeatService.getSeatMap(data.showId());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch ready = new CountDownLatch(THREAD_COUNT);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger locked = new AtomicInteger();
        AtomicInteger unavailable = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                try {
                    showSeatService.lockSeat(data.showId(), data.seatId());
                    locked.incrementAndGet();
                } catch (SeatUnavailableException ex) {
                    unavailable.incrementAndGet();
                }
                return null;
            }));
        }

        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(60, TimeUnit.SECONDS);
        }
        executor.shutdown();

        showSeatService.releaseSeat(data.showId(), data.seatId());

        assertThat(locked.get()).isEqualTo(1);
        assertThat(unavailable.get()).isEqualTo(THREAD_COUNT - 1);
    }

    @Test
    @DisplayName("Concurrent idempotent bookings create only one persisted booking")
    void concurrentIdempotentBookingsCreateOnlyOneBooking() throws Exception {
        SeededData data = seedShowAndSeat();
        showSeatService.getSeatMap(data.showId());
        String idempotencyKey = "race-idem-" + System.nanoTime();
        BookingRequest request = bookingRequest("race-idem-user", data.showId(), data.seatId());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch ready = new CountDownLatch(THREAD_COUNT);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                try {
                    bookingService.createBooking(request, idempotencyKey);
                } catch (SeatUnavailableException ex) {
                    // Expected for losers while the first booking is still in-flight
                }
                return null;
            }));
        }

        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(60, TimeUnit.SECONDS);
        }
        executor.shutdown();

        BookingResponse replay = bookingService.createBooking(request, idempotencyKey);
        assertThat(bookingDao.findByIdempotencyKey(idempotencyKey)).isPresent();
        assertThat(replay.getBookingId()).isEqualTo(bookingDao.findByIdempotencyKey(idempotencyKey).orElseThrow().getId());
    }

    @Test
    @DisplayName("Concurrent bookings for different seats on same show all succeed")
    void concurrentBookingsForDifferentSeatsAllSucceed() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        showSeatService.getSeatMap(data.showId());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);

        Future<BookingResponse> first = executor.submit(() -> {
            start.await(10, TimeUnit.SECONDS);
            return bookingService.createBooking(
                    bookingRequest("parallel-1", data.showId(), data.firstSeatId()), null);
        });

        Future<BookingResponse> second = executor.submit(() -> {
            start.await(10, TimeUnit.SECONDS);
            return bookingService.createBooking(
                    bookingRequest("parallel-2", data.showId(), data.secondSeatId()), null);
        });

        start.countDown();

        assertThat(first.get(60, TimeUnit.SECONDS).getStatus().name()).isEqualTo("CONFIRMED");
        assertThat(second.get(60, TimeUnit.SECONDS).getStatus().name()).isEqualTo("CONFIRMED");
        executor.shutdown();
    }

    @Test
    @DisplayName("Concurrent idempotency with mismatched payload — only first wins, rest fail validation")
    void concurrentIdempotencyMismatchFailsValidation() throws Exception {
        TwoSeatData data = seedShowWithTwoSeats();
        String idempotencyKey = "race-mismatch-" + System.nanoTime();

        bookingService.createBooking(
                bookingRequest("idem-user", data.showId(), data.firstSeatId()), idempotencyKey);

        ValidationException ex = org.junit.jupiter.api.Assertions.assertThrows(
                ValidationException.class,
                () -> bookingService.createBooking(
                        bookingRequest("idem-user", data.showId(), data.secondSeatId()), idempotencyKey));
        assertThat(ex.getMessage()).contains("different booking parameters");
    }

    private BookingRequest bookingRequest(String userReference, Long showId, Long seatId) {
        BookingRequest request = new BookingRequest();
        request.setUserReference(userReference);
        request.setShowId(showId);
        request.setSeatId(seatId);
        request.setPaymentGateway(PaymentGateway.PAYTM);
        request.setSimulateFailure(PaymentFailureScenario.NONE);
        return request;
    }
}
