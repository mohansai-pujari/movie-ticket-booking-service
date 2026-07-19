package com.movieticket.booking.booking;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.bookings.dao.BookingDao;
import com.movieticket.booking.seats.dao.ShowSeatDao;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.shows.entity.Show;
import com.movieticket.booking.seats.entity.ShowSeat;
import com.movieticket.booking.commonutil.enums.BookingStatus;
import com.movieticket.booking.commonutil.enums.ShowSeatStatus;
import com.movieticket.booking.seats.service.ShowSeatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ShowSeatHoldIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShowSeatService showSeatService;

    @Autowired
    private ShowSeatDao showSeatDao;

    @Autowired
    private BookingDao bookingDao;

    @Test
    @DisplayName("Expired HELD seats are released by hold sweeper")
    void holdSweeperReleasesExpiredHolds() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk());

        ShowSeat showSeat = showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()).orElseThrow();
        showSeat.setStatus(ShowSeatStatus.HELD);
        showSeat.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        showSeatDao.save(showSeat);

        int released = showSeatService.releaseExpiredHolds();

        assertThat(released).isEqualTo(1);
        assertThat(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()))
                .get()
                .extracting(ShowSeat::getStatus)
                .isEqualTo(ShowSeatStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Hold sweeper skips seats with PAYMENT_PENDING booking")
    void holdSweeperSkipsPaymentPendingBookings() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk());

        Booking booking = new Booking();
        booking.setUserReference("hold-pending-user");
        booking.setShow(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId())
                .orElseThrow().getShow());
        booking.setSeat(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId())
                .orElseThrow().getSeat());
        booking.setStatus(BookingStatus.PAYMENT_PENDING);
        applyStandardPricingSnapshot(booking);
        booking = bookingDao.save(booking);

        ShowSeat showSeat = showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()).orElseThrow();
        showSeat.setStatus(ShowSeatStatus.HELD);
        showSeat.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        showSeat.setBooking(booking);
        showSeatDao.save(showSeat);

        int released = showSeatService.releaseExpiredHolds();

        assertThat(released).isZero();
        assertThat(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()))
                .get()
                .extracting(ShowSeat::getStatus)
                .isEqualTo(ShowSeatStatus.HELD);
    }

    @Test
    @DisplayName("Seat map reflects BOOKED status after successful booking")
    void seatMapShowsBookedAfterConfirmation() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson("hold-map-user", data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.seatId == %d)].status".formatted(data.seatId())).value("BOOKED"));
    }

    @Test
    @DisplayName("Expired hold marks linked booking as EXPIRED when no payment pending")
    void expiredHoldMarksBookingExpired() throws Exception {
        SeededData data = seedShowAndSeat();

        mockMvc.perform(get("/v1/shows/{id}/seats", data.showId()))
                .andExpect(status().isOk());

        Booking booking = new Booking();
        Show show = showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()).orElseThrow().getShow();
        booking.setUserReference("expired-hold-user");
        booking.setShow(show);
        booking.setSeat(showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()).orElseThrow().getSeat());
        booking.setStatus(BookingStatus.SEAT_HELD);
        applyStandardPricingSnapshot(booking);
        booking = bookingDao.save(booking);

        ShowSeat showSeat = showSeatDao.findByShow_IdAndSeat_Id(data.showId(), data.seatId()).orElseThrow();
        showSeat.setStatus(ShowSeatStatus.HELD);
        showSeat.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        showSeat.setBooking(booking);
        showSeatDao.save(showSeat);

        showSeatService.releaseExpiredHolds();

        assertThat(bookingDao.findById(booking.getId()))
                .get()
                .extracting(Booking::getStatus)
                .isEqualTo(BookingStatus.EXPIRED);
    }
}
