package com.movieticket.booking.seats.util;

import com.movieticket.booking.commonutil.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatRowRangeParserTest {

    @Test
    @DisplayName("Parses row range b1-b12 into twelve seats")
    void parsesRowRange() {
        List<SeatRowRangeParser.ParsedSeat> seats = SeatRowRangeParser.parseSpecification("b1-b12");
        assertThat(seats).hasSize(12);
        assertThat(seats.get(0).label()).isEqualTo("B1");
        assertThat(seats.get(11).label()).isEqualTo("B12");
    }

    @Test
    @DisplayName("Parses single seat token")
    void parsesSingleSeat() {
        List<SeatRowRangeParser.ParsedSeat> seats = SeatRowRangeParser.parseSpecification("a1");
        assertThat(seats).hasSize(1);
        assertThat(seats.get(0).label()).isEqualTo("A1");
    }

    @Test
    @DisplayName("Rejects invalid range order")
    void rejectsInvalidRange() {
        assertThatThrownBy(() -> SeatRowRangeParser.parseSpecification("b12-b1"))
                .isInstanceOf(ValidationException.class);
    }
}
