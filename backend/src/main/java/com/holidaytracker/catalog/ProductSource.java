package com.holidaytracker.catalog;

import java.util.List;
import java.util.Optional;

/**
 * A place products can be found and re-checked: a retailer API, a shopping-search API, or the demo catalog.
 * Every Spring bean implementing this is picked up by {@link CatalogService}, so adding a store means adding a bean
 * (typically enabled only when its API key is configured).
 */
public interface ProductSource {

    /** Stable identifier stored on tracked items, e.g. "bestbuy". Never change it once items reference it. */
    String id();

    /** Name shown to users, e.g. "Best Buy". */
    String displayName();

    List<ProductOffer> search(String query, int limit);

    /** Current price and stock for a product found earlier, or empty if the store no longer lists it. */
    Optional<ProductOffer> fetch(String productId);
}
