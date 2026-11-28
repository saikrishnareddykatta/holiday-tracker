package com.holidaytracker.item;

import jakarta.validation.constraints.NotNull;

public record StockUpdateRequest(@NotNull StockStatus stockStatus) {
}
