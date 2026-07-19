package com.movieticket.booking.theaters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class TheaterBulkSeatIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST bulk seats creates seats and GET screens shows price range")
    void bulkCreateSeatsAndFetchPriceRange() throws Exception {
        String createTheater = """
                {
                  "name": "PVR Multiplex",
                  "address": "Phoenix Mall, Mumbai",
                  "city": "Mumbai",
                  "theaterType": "MULTIPLEX",
                  "screenCount": 2,
                  "dynamicPricingEnabled": true
                }
                """;

        MvcResult theaterResult = mockMvc.perform(post("/v1/theaters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createTheater))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.theaterType").value("MULTIPLEX"))
                .andExpect(jsonPath("$.screens.length()").value(2))
                .andReturn();

        JsonNode theater = objectMapper.readTree(theaterResult.getResponse().getContentAsString());
        long theaterId = theater.get("id").asLong();
        long screenId = theater.get("screens").get(0).get("id").asLong();

        String bulkSeats = """
                {
                  "totalSeats": 12,
                  "categories": [
                    {
                      "category": "PLATINUM",
                      "seatCount": 2,
                      "price": 400,
                      "rows": ["a1-a2"]
                    },
                    {
                      "category": "GOLD",
                      "seatCount": 4,
                      "price": 200,
                      "rows": ["b1-b4"]
                    },
                    {
                      "category": "REGULAR",
                      "seatCount": 6,
                      "price": 150,
                      "rows": ["c1-c6"]
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/v1/theaters/{theaterId}/screens/{screenId}/seats/bulk", theaterId, screenId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkSeats))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatsCreated").value(12))
                .andExpect(jsonPath("$.totalSeats").value(12));

        mockMvc.perform(get("/v1/theaters/{id}", theaterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.screens[0].seatCount").value(12))
                .andExpect(jsonPath("$.screens[0].priceRange.minPrice").value(150.0))
                .andExpect(jsonPath("$.screens[0].priceRange.maxPrice").value(400.0))
                .andExpect(jsonPath("$.priceRange.minPrice").value(150.0))
                .andExpect(jsonPath("$.priceRange.maxPrice").value(400.0));
    }
}
