package com.holidaytracker.catalog;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.holidaytracker.IntegrationTest;
import com.holidaytracker.item.StockStatus;
import org.junit.jupiter.api.Test;

class CatalogApiIT extends IntegrationTest {

    @Test
    void searchCombinesResultsFromEveryStore() throws Exception {
        testStore.put("search-1", "Noise-Cancelling Headphones Deluxe", "199.00", StockStatus.IN_STOCK);

        mvc.perform(get("/api/products/search").param("q", "headphones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].source", hasItems("demo-a", "demo-b", "test-store")))
                .andExpect(jsonPath("$[*].title", everyItem(containsStringIgnoringCase("headphones"))))
                .andExpect(jsonPath("$[0].storeName").exists())
                .andExpect(jsonPath("$[0].price").isNumber());
    }

    @Test
    void searchWithNoMatchesReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "zzqqxx"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void searchRejectsTooShortQuery() throws Exception {
        mvc.perform(get("/api/products/search").param("q", " a "))
                .andExpect(status().isBadRequest());
    }
}
