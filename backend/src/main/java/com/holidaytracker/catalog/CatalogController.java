package com.holidaytracker.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** Searches every connected store for products matching {@code q}. */
    @GetMapping("/search")
    public List<ProductOffer> search(@RequestParam String q) {
        return catalog.search(q);
    }
}
