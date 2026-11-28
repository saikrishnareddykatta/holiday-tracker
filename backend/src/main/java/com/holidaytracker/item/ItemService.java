package com.holidaytracker.item;

import com.holidaytracker.catalog.CatalogService;
import com.holidaytracker.catalog.ProductOffer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ItemService {

    private static final Logger log = LoggerFactory.getLogger(ItemService.class);

    private final ItemRepository repository;
    private final CatalogService catalog;

    public ItemService(ItemRepository repository, CatalogService catalog) {
        this.repository = repository;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public List<Item> list(StockStatus stock, Boolean watch) {
        Specification<Item> spec = Specification.where(null);
        if (stock != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("stockStatus"), stock));
        }
        if (watch != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("restockWatch"), watch));
        }
        return repository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional(readOnly = true)
    public Item get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ItemNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Long> linkedItemIds() {
        return repository.findLinkedIds();
    }

    public Item create(ItemRequest req) {
        validateRange(req);
        Item item = new Item();
        applyUserFields(item, req);
        if (hasLink(req)) {
            ProductOffer offer = catalog.fetch(req.source(), req.productId())
                    .orElseThrow(() -> new IllegalArgumentException("That product is no longer available"));
            item.setSource(offer.source());
            item.setProductId(offer.productId());
            applyOffer(item, offer);
        } else {
            applyManualFields(item, req);
        }
        return repository.save(item);
    }

    /** Store-linked items keep their store data; only the user's own fields (name, range, watch) change. */
    public Item update(Long id, ItemRequest req) {
        validateRange(req);
        Item item = get(id);
        StockStatus previous = item.getStockStatus();
        applyUserFields(item, req);
        if (!item.isLinked()) {
            applyManualFields(item, req);
            notifyIfRestocked(item, previous);
        }
        return item;
    }

    public Item updateStock(Long id, StockStatus status) {
        Item item = get(id);
        if (item.isLinked()) {
            throw new IllegalArgumentException("Stock for items linked to a store is checked automatically");
        }
        StockStatus previous = item.getStockStatus();
        item.setStockStatus(status);
        notifyIfRestocked(item, previous);
        return item;
    }

    /** Re-checks one linked item against its store now (used by the scheduler and the "Check now" button). */
    public Item refresh(Long id) {
        Item item = get(id);
        if (!item.isLinked()) {
            throw new IllegalArgumentException("Only items linked to a store can be checked");
        }
        StockStatus previous = item.getStockStatus();
        Optional<ProductOffer> offer = catalog.fetch(item.getSource(), item.getProductId());
        if (offer.isPresent()) {
            applyOffer(item, offer.get());
        } else {
            // The store stopped listing it; keep the last known price but don't claim it's in stock.
            item.setStockStatus(StockStatus.UNKNOWN);
            item.setLastCheckedAt(Instant.now());
        }
        notifyIfRestocked(item, previous);
        return item;
    }

    public void delete(Long id) {
        repository.delete(get(id));
    }

    private static boolean hasLink(ItemRequest req) {
        boolean hasSource = req.source() != null && !req.source().isBlank();
        boolean hasProduct = req.productId() != null && !req.productId().isBlank();
        if (hasSource != hasProduct) {
            throw new IllegalArgumentException("source and productId must be sent together");
        }
        return hasSource;
    }

    private static void applyUserFields(Item item, ItemRequest req) {
        item.setName(req.name().trim());
        item.setMinPrice(req.minPrice());
        item.setMaxPrice(req.maxPrice());
        item.setRestockWatch(Boolean.TRUE.equals(req.restockWatch()));
    }

    private static void applyManualFields(Item item, ItemRequest req) {
        item.setUrl(req.url() == null || req.url().isBlank() ? null : req.url().trim());
        item.setCurrentPrice(req.currentPrice());
        item.setStockStatus(req.stockStatus() == null ? StockStatus.UNKNOWN : req.stockStatus());
    }

    private static void applyOffer(Item item, ProductOffer offer) {
        item.setStoreName(offer.storeName());
        item.setUrl(offer.url());
        item.setImageUrl(offer.imageUrl());
        item.setCurrentPrice(offer.price());
        item.setStockStatus(offer.stockStatus() == null ? StockStatus.UNKNOWN : offer.stockStatus());
        item.setLastCheckedAt(Instant.now());
    }

    private void validateRange(ItemRequest req) {
        if (req.minPrice() != null && req.maxPrice() != null && req.minPrice().compareTo(req.maxPrice()) > 0) {
            throw new IllegalArgumentException("minPrice cannot be greater than maxPrice");
        }
    }

    /** Hook for the notification step: today it logs, later it publishes to SES/SNS. */
    private void notifyIfRestocked(Item item, StockStatus previous) {
        if (item.isRestockWatch()
                && previous == StockStatus.OUT_OF_STOCK
                && item.getStockStatus() == StockStatus.IN_STOCK) {
            log.info("Restock alert: '{}' (id={}) is back in stock", item.getName(), item.getId());
        }
    }
}
