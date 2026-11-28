package com.holidaytracker.catalog;

import com.holidaytracker.item.StockStatus;
import java.math.BigDecimal;

/** One product as one store currently lists it. {@code source} + {@code productId} identify it for later refreshes. */
public record ProductOffer(
        String source,
        String storeName,
        String productId,
        String title,
        String url,
        String imageUrl,
        BigDecimal price,
        StockStatus stockStatus) {
}
