package com.holidaytracker.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.holidaytracker.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;

/** Items picked from catalog search: price and stock come from the store and are refreshed, not typed in. */
@ExtendWith(OutputCaptureExtension.class)
class LinkedItemIT extends IntegrationTest {

    @Autowired
    ItemService itemService;

    private long track(String productId, String extraJson) throws Exception {
        String body = """
                {"name":"My headphones","source":"test-store","productId":"%s","minPrice":50,"maxPrice":100%s}"""
                .formatted(productId, extraJson);
        String json = mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void trackingAProductTakesPriceAndStockFromTheStore() throws Exception {
        testStore.put("link-1", "Headphones X", "80.00", StockStatus.OUT_OF_STOCK);

        // currentPrice / stockStatus / url sent by the client are ignored for linked items.
        long id = track("link-1", ",\"currentPrice\":1,\"stockStatus\":\"IN_STOCK\",\"url\":\"https://evil.example\"");

        mvc.perform(get("/api/items/{id}", id))
                .andExpect(jsonPath("$.currentPrice").value(80.00))
                .andExpect(jsonPath("$.stockStatus").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.url").value("https://test.store/p/link-1"))
                .andExpect(jsonPath("$.storeName").value("Test Store"))
                .andExpect(jsonPath("$.source").value("test-store"))
                .andExpect(jsonPath("$.inPriceRange").value(true))
                .andExpect(jsonPath("$.lastCheckedAt").exists());
    }

    @Test
    void rejectsUnknownProductOrSource() throws Exception {
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"source\":\"test-store\",\"productId\":\"does-not-exist\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"source\":\"no-such-store\",\"productId\":\"p\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"source\":\"test-store\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshPicksUpNewPriceAndSendsRestockAlert(CapturedOutput output) throws Exception {
        testStore.put("link-2", "Headphones Y", "120.00", StockStatus.OUT_OF_STOCK);
        long id = track("link-2", ",\"restockWatch\":true");

        testStore.put("link-2", "Headphones Y", "95.00", StockStatus.IN_STOCK);
        mvc.perform(post("/api/items/{id}/refresh", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPrice").value(95.00))
                .andExpect(jsonPath("$.stockStatus").value("IN_STOCK"))
                .andExpect(jsonPath("$.inPriceRange").value(true));

        assertThat(output).contains("Restock alert: 'My headphones' (id=" + id + ")");
    }

    @Test
    void delistedProductBecomesUnknownButKeepsLastPrice() throws Exception {
        testStore.put("link-3", "Headphones Z", "70.00", StockStatus.IN_STOCK);
        long id = track("link-3", "");

        testStore.remove("link-3");
        mvc.perform(post("/api/items/{id}/refresh", id))
                .andExpect(jsonPath("$.stockStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.currentPrice").value(70.00));
    }

    @Test
    void updateChangesOnlyUserFieldsAndStockCannotBeSetByHand() throws Exception {
        testStore.put("link-4", "Headphones W", "60.00", StockStatus.IN_STOCK);
        long id = track("link-4", "");

        mvc.perform(put("/api/items/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"maxPrice\":55,\"currentPrice\":1,\"stockStatus\":\"OUT_OF_STOCK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.currentPrice").value(60.00))
                .andExpect(jsonPath("$.stockStatus").value("IN_STOCK"))
                .andExpect(jsonPath("$.inPriceRange").value(false))
                .andExpect(jsonPath("$.source").value("test-store"));

        mvc.perform(patch("/api/items/{id}/stock", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockStatus\":\"OUT_OF_STOCK\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void manualItemsCannotBeRefreshed() throws Exception {
        String json = mvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hand-made gift\"}"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(json, "$.id")).longValue();

        mvc.perform(post("/api/items/{id}/refresh", id)).andExpect(status().isBadRequest());
    }

    @Test
    void scheduledJobRefreshesLinkedItemsAndSkipsFailures() throws Exception {
        testStore.put("link-5", "Headphones V", "90.00", StockStatus.IN_STOCK);
        long id = track("link-5", "");
        testStore.put("link-5", "Headphones V", "85.00", StockStatus.OUT_OF_STOCK);

        new PriceCheckJob(itemService).run();

        Item item = itemService.get(id);
        assertThat(item.getCurrentPrice()).isEqualByComparingTo("85.00");
        assertThat(item.getStockStatus()).isEqualTo(StockStatus.OUT_OF_STOCK);
    }
}
