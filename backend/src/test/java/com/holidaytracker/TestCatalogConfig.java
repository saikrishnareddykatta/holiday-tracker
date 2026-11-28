package com.holidaytracker;

import com.holidaytracker.catalog.ProductOffer;
import com.holidaytracker.catalog.ProductSource;
import com.holidaytracker.item.StockStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Adds a store whose products tests control, alongside the demo stores. */
@TestConfiguration
public class TestCatalogConfig {

    @Bean
    TestStore testStore() {
        return new TestStore();
    }

    public static class TestStore implements ProductSource {

        private final Map<String, ProductOffer> products = new ConcurrentHashMap<>();

        /** Adds or replaces a product. Use a unique productId per test: the store is shared. */
        public void put(String productId, String title, String price, StockStatus stock) {
            products.put(productId, new ProductOffer(id(), displayName(), productId, title,
                    "https://test.store/p/" + productId, null, new BigDecimal(price), stock));
        }

        public void remove(String productId) {
            products.remove(productId);
        }

        @Override public String id() { return "test-store"; }
        @Override public String displayName() { return "Test Store"; }

        @Override
        public List<ProductOffer> search(String query, int limit) {
            String q = query.toLowerCase(Locale.ROOT);
            return products.values().stream()
                    .filter(p -> p.title().toLowerCase(Locale.ROOT).contains(q))
                    .limit(limit).toList();
        }

        @Override
        public Optional<ProductOffer> fetch(String productId) {
            return Optional.ofNullable(products.get(productId));
        }
    }
}
