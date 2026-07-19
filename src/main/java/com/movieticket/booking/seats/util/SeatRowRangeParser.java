package com.movieticket.booking.seats.util;

import com.movieticket.booking.commonutil.exception.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SeatRowRangeParser {

    private static final Pattern SEAT_TOKEN = Pattern.compile("^([A-Za-z]+)(\\d+)$");

    private SeatRowRangeParser() {
    }

    public record ParsedSeat(String rowLabel, int seatNumber) {
        public String label() {
            return rowLabel + seatNumber;
        }
    }

    public static List<ParsedSeat> parseSpecification(String specification) {
        if (specification == null || specification.isBlank()) {
            throw new ValidationException("Row specification must not be blank");
        }
        String trimmed = specification.trim();
        if (trimmed.contains("-")) {
            String[] parts = trimmed.split("-", 2);
            if (parts.length != 2) {
                throw new ValidationException("Invalid row range: " + specification);
            }
            ParsedSeat start = parseToken(parts[0]);
            ParsedSeat end = parseToken(parts[1]);
            if (!start.rowLabel().equalsIgnoreCase(end.rowLabel())) {
                throw new ValidationException("Row range must stay within one row: " + specification);
            }
            if (start.seatNumber() > end.seatNumber()) {
                throw new ValidationException("Invalid row range order: " + specification);
            }
            List<ParsedSeat> seats = new ArrayList<>();
            for (int seatNumber = start.seatNumber(); seatNumber <= end.seatNumber(); seatNumber++) {
                seats.add(new ParsedSeat(start.rowLabel().toUpperCase(), seatNumber));
            }
            return seats;
        }
        return List.of(parseToken(trimmed));
    }

    private static ParsedSeat parseToken(String token) {
        Matcher matcher = SEAT_TOKEN.matcher(token.trim());
        if (!matcher.matches()) {
            throw new ValidationException("Invalid seat token: " + token + " (expected format like a1 or b12)");
        }
        return new ParsedSeat(matcher.group(1).toUpperCase(), Integer.parseInt(matcher.group(2)));
    }
}
