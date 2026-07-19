package com.movieticket.booking.bookings.service;

import com.movieticket.booking.bookings.dao.BookingSeatDao;
import com.movieticket.booking.bookings.dto.BookingTicketResponse;
import com.movieticket.booking.bookings.entity.Booking;
import com.movieticket.booking.bookings.entity.BookingSeat;
import com.movieticket.booking.seats.entity.Seat;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class BookingTicketMapper {

    private final BookingSeatDao bookingSeatDao;

    public BookingTicketMapper(BookingSeatDao bookingSeatDao) {
        this.bookingSeatDao = bookingSeatDao;
    }

    public List<BookingTicketResponse> resolveTickets(Booking booking) {
        return resolveTickets(booking.getId(), booking.getSeat());
    }

    public List<BookingTicketResponse> resolveTickets(Long bookingId, Seat fallbackSeat) {
        List<BookingSeat> bookingSeats = bookingSeatDao.findByBookingIdWithSeat(bookingId);
        if (bookingSeats.isEmpty()) {
            return List.of(toTicket(fallbackSeat));
        }
        return bookingSeats.stream().map(bookingSeat -> toTicket(bookingSeat.getSeat())).toList();
    }

    public Map<Long, List<BookingTicketResponse>> resolveTicketsByBookingId(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return Map.of();
        }
        List<Long> bookingIds = bookings.stream().map(Booking::getId).toList();
        List<BookingSeat> bookingSeats = bookingSeatDao.findByBookingIdInWithSeat(bookingIds);

        Map<Long, List<BookingTicketResponse>> ticketsByBookingId = new HashMap<>();
        for (BookingSeat bookingSeat : bookingSeats) {
            ticketsByBookingId
                    .computeIfAbsent(bookingSeat.getBooking().getId(), ignored -> new ArrayList<>())
                    .add(toTicket(bookingSeat.getSeat()));
        }
        for (Booking booking : bookings) {
            ticketsByBookingId.computeIfAbsent(booking.getId(),
                    ignored -> new ArrayList<>(List.of(toTicket(booking.getSeat()))));
        }
        return ticketsByBookingId;
    }

    private BookingTicketResponse toTicket(Seat seat) {
        BookingTicketResponse ticket = new BookingTicketResponse();
        ticket.setSeatId(seat.getId());
        ticket.setRowLabel(seat.getRowLabel());
        ticket.setSeatNumber(seat.getSeatNumber());
        ticket.setSeatLabel(seat.getRowLabel() + seat.getSeatNumber());
        ticket.setSeatCategory(seat.getSeatType().name());
        ticket.setBasePrice(seat.getBasePrice());
        return ticket;
    }
}
