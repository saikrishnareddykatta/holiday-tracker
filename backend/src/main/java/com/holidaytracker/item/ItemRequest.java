package com.holidaytracker.item;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Create/update payload. To track a product found via /api/products/search, send its {@code source} and
 * {@code productId}: the server then fills url, price and stock from the store and ignores those fields here.
 * Without them the item is manual and url/currentPrice/stockStatus are taken as given.
 */
public record ItemRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String url,
        @DecimalMin("0.0") BigDecimal minPrice,
        @DecimalMin("0.0") BigDecimal maxPrice,
        @DecimalMin("0.0") BigDecimal currentPrice,
        StockStatus stockStatus,
        Boolean restockWatch,
        @Size(max = 50) String source,
        @Size(max = 200) String productId) {
}
