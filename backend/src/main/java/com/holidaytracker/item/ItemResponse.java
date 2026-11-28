package com.holidaytracker.item;

import java.math.BigDecimal;
import java.time.Instant;

public record ItemResponse(
        Long id,
        String name,
        String url,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal currentPrice,
        StockStatus stockStatus,
        boolean restockWatch,
        boolean inPriceRange,
        String source,
        String productId,
        String storeName,
        String imageUrl,
        Instant lastCheckedAt,
        Instant createdAt,
        Instant updatedAt) {

    public static ItemResponse from(Item i) {
        return new ItemResponse(i.getId(), i.getName(), i.getUrl(), i.getMinPrice(), i.getMaxPrice(),
                i.getCurrentPrice(), i.getStockStatus(), i.isRestockWatch(), i.isInPriceRange(),
                i.getSource(), i.getProductId(), i.getStoreName(), i.getImageUrl(), i.getLastCheckedAt(),
                i.getCreatedAt(), i.getUpdatedAt());
    }
}
