package com.holidaytracker.item;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.holidaytracker.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Manual items: added by name without a store match, price and stock edited by hand. */
class ItemApiIT extends IntegrationTest {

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
