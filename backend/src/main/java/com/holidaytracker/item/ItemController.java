package com.holidaytracker.item;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService service;

    public ItemController(ItemService service) {
        this.service = service;
    }

    @GetMapping
    public List<ItemResponse> list(@RequestParam(required = false) StockStatus stock,
                                   @RequestParam(required = false) Boolean watch) {
        return service.list(stock, watch).stream().map(ItemResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable Long id) {
        return ItemResponse.from(service.get(id));
    }

    @PostMapping
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody ItemRequest req) {
        ItemResponse created = ItemResponse.from(service.create(req));
        return ResponseEntity.created(URI.create("/api/items/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemRequest req) {
        return ItemResponse.from(service.update(id, req));
    }

    @PatchMapping("/{id}/stock")
    public ItemResponse updateStock(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest req) {
        return ItemResponse.from(service.updateStock(id, req.stockStatus()));
    }

    /** Re-checks a store-linked item's price and stock right away. */
    @PostMapping("/{id}/refresh")
    public ItemResponse refresh(@PathVariable Long id) {
        return ItemResponse.from(service.refresh(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
