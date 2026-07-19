package com.movieticket.booking.booking;

import com.jayway.jsonpath.JsonPath;
import com.movieticket.booking.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /v1/bookings/{id}/invoice returns payment invoice after successful booking")
    void paymentInvoiceAfterBooking() throws Exception {
        SeededData data = seedShowAndSeat();
        String user = "invoice-user";

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(get("/v1/bookings/{id}/invoice", bookingId)
                        .param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PAYMENT"))
                .andExpect(jsonPath("$.invoiceNumber").value("INV-" + bookingId + "-PAYMENT"))
                .andExpect(jsonPath("$.totalAmount").value(257.83))
                .andExpect(jsonPath("$.pricing.convenienceFee").value(18.50))
                .andExpect(jsonPath("$.gatewayTxnId").exists());
    }

    @Test
    @DisplayName("GET /v1/bookings/{id}/invoice?type=REFUND returns refund invoice after cancellation")
    void refundInvoiceAfterCancellation() throws Exception {
        SeededData data = seedCancellableShowAndSeat();
        enableCancellation(data.theaterId());
        String user = "refund-invoice-user";

        MvcResult booking = mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequestJson(user, data.showId(), data.seatId(), "PAYTM", "NONE")))
                .andExpect(status().isCreated())
                .andReturn();

        Number bookingId = JsonPath.read(booking.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/v1/bookings/{id}", bookingId)
                        .param("userReference", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refundInvoice.type").value("REFUND"));

        mockMvc.perform(get("/v1/bookings/{id}/invoice", bookingId)
                        .param("userReference", user)
                        .param("type", "REFUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("REFUND"))
                .andExpect(jsonPath("$.refundGatewayTxnId").exists());
    }
}
