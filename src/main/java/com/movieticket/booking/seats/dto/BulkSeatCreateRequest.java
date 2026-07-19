package com.movieticket.booking.seats.dto;

import com.movieticket.booking.commonutil.enums.SeatType;

import java.math.BigDecimal;
import java.util.List;

public class BulkSeatCreateRequest {

    private Integer totalSeats;
    private List<SeatCategorySpec> categories;

    public Integer getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(Integer totalSeats) {
        this.totalSeats = totalSeats;
    }

    public List<SeatCategorySpec> getCategories() {
        return categories;
    }

    public void setCategories(List<SeatCategorySpec> categories) {
        this.categories = categories;
    }

    public static class SeatCategorySpec {

        private SeatType category;
        private Integer seatCount;
        private BigDecimal price;
        private List<String> rows;

        public SeatType getCategory() {
            return category;
        }

        public void setCategory(SeatType category) {
            this.category = category;
        }

        public Integer getSeatCount() {
            return seatCount;
        }

        public void setSeatCount(Integer seatCount) {
            this.seatCount = seatCount;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public void setPrice(BigDecimal price) {
            this.price = price;
        }

        public List<String> getRows() {
            return rows;
        }

        public void setRows(List<String> rows) {
            this.rows = rows;
        }
    }
}
