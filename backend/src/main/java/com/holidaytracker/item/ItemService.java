package com.holidaytracker.item;

import java.util.List;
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

    public ItemService(ItemRepository repository) {
        this.repository = repository;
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

    public Item create(ItemRequest req) {
        validateRange(req);
        Item item = new Item();
        apply(item, req);
        return repository.save(item);
    }

    public Item update(Long id, ItemRequest req) {
        validateRange(req);
        Item item = get(id);
        StockStatus previous = item.getStockStatus();
        apply(item, req);
        notifyIfRestocked(item, previous);
        return item;
    }

    public Item updateStock(Long id, StockStatus status) {
        Item item = get(id);
        StockStatus previous = item.getStockStatus();
        item.setStockStatus(status);
        notifyIfRestocked(item, previous);
        return item;
    }

    public void delete(Long id) {
        repository.delete(get(id));
    }

    private void apply(Item item, ItemRequest req) {
        item.setName(req.name().trim());
        item.setUrl(req.url() == null || req.url().isBlank() ? null : req.url().trim());
        item.setMinPrice(req.minPrice());
        item.setMaxPrice(req.maxPrice());
        item.setCurrentPrice(req.currentPrice());
        item.setStockStatus(req.stockStatus() == null ? StockStatus.UNKNOWN : req.stockStatus());
        item.setRestockWatch(Boolean.TRUE.equals(req.restockWatch()));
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
