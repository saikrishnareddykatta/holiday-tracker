package com.holidaytracker.item;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ItemRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String url,
        @DecimalMin("0.0") BigDecimal minPrice,
        @DecimalMin("0.0") BigDecimal maxPrice,
        @DecimalMin("0.0") BigDecimal currentPrice,
        StockStatus stockStatus,
        Boolean restockWatch) {
}
