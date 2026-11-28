package com.holidaytracker.item;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs against a real PostgreSQL (Testcontainers), so Flyway migrations are exercised too. Needs Docker. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ItemApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mvc;

    private static final String VALID = """
            {"name":"LEGO Icons set","minPrice":50,"maxPrice":120,"currentPrice":99.99,
             "stockStatus":"OUT_OF_STOCK","restockWatch":true}""";

    @Test
    void createsAndReadsItem() throws Exception {
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.inPriceRange").value(true))
                .andExpect(jsonPath("$.stockStatus").value("OUT_OF_STOCK"));
    }

    @Test
    void rejectsBlankName() throws Exception {
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMinGreaterThanMax() throws Exception {
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bad range\",\"minPrice\":200,\"maxPrice\":100}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersByStockStatus() throws Exception {
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/items").param("stock", "OUT_OF_STOCK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockStatus").value("OUT_OF_STOCK"));
    }

    @Test
    void returns404ForMissingItem() throws Exception {
        mvc.perform(get("/api/items/999999")).andExpect(status().isNotFound());
    }
}
