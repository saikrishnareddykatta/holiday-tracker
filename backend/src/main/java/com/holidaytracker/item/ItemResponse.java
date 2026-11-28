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
        Instant createdAt,
        Instant updatedAt) {

    public static ItemResponse from(Item i) {
        return new ItemResponse(i.getId(), i.getName(), i.getUrl(), i.getMinPrice(), i.getMaxPrice(),
                i.getCurrentPrice(), i.getStockStatus(), i.isRestockWatch(), i.isInPriceRange(),
                i.getCreatedAt(), i.getUpdatedAt());
    }
}
