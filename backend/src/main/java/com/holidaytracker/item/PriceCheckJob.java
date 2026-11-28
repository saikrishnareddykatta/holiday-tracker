package com.holidaytracker.item;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically refreshes price and stock for every store-linked item. Each item is refreshed in its own transaction,
 * so one failing store or product doesn't stop the rest. Disable with app.price-check.enabled=false.
 *
 * <p>Runs in every app instance: before running more than one backend instance, add a lock (e.g. ShedLock).
 */
@Component
@ConditionalOnProperty(name = "app.price-check.enabled", havingValue = "true", matchIfMissing = true)
public class PriceCheckJob {

    private static final Logger log = LoggerFactory.getLogger(PriceCheckJob.class);

    private final ItemService items;

    public PriceCheckJob(ItemService items) {
        this.items = items;
    }

    @Scheduled(initialDelayString = "${app.price-check.initial-delay:PT1M}",
               fixedDelayString = "${app.price-check.interval:PT30M}")
    public void run() {
        int ok = 0, failed = 0;
        for (Long id : items.linkedItemIds()) {
            try {
                items.refresh(id);
                ok++;
            } catch (RuntimeException e) {
                failed++;
                log.warn("Price check failed for item {}: {}", id, e.toString());
            }
        }
        log.info("Price check finished: {} refreshed, {} failed", ok, failed);
    }
}
