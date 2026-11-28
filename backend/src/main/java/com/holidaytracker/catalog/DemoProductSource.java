package com.holidaytracker.catalog;

import com.holidaytracker.item.StockStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Made-up store used until real sources are connected. Search is deterministic; {@link #fetch} nudges the price and
 * occasionally flips stock so the scheduled checker and restock alerts have something to react to.
 */
public class DemoProductSource implements ProductSource {

    private record DemoProduct(String id, String title, BigDecimal basePrice) {}

    private static final List<DemoProduct> PRODUCTS = List.of(
            p("headphones-nc", "Noise-Cancelling Wireless Headphones", "279.99"),
            p("headphones-sport", "Sport Wireless Earbuds", "89.99"),
            p("speaker-mini", "Portable Bluetooth Speaker", "59.99"),
            p("watch-smart", "Smart Watch with Heart-Rate Monitor", "249.00"),
            p("tracker-fit", "Fitness Tracker Band", "49.95"),
            p("stream-4k", "4K Streaming Stick", "39.99"),
            p("console-handheld", "Handheld Game Console", "299.99"),
            p("controller-pro", "Pro Wireless Game Controller", "69.99"),
            p("blocks-castle", "Building Blocks Castle Set (1,200 pieces)", "119.99"),
            p("blocks-starter", "Building Blocks Starter Box", "29.99"),
            p("drone-mini", "Mini Camera Drone", "179.00"),
            p("ereader", "E-Reader with Warm Light", "139.99"),
            p("tablet-10", "10-inch Tablet, 64 GB", "199.99"),
            p("air-fryer", "5-Quart Air Fryer", "89.00"),
            p("espresso", "Espresso Machine with Milk Frother", "349.00"),
            p("blender", "High-Speed Blender", "129.00"),
            p("robot-vacuum", "Robot Vacuum Cleaner", "229.99"),
            p("camera-instant", "Instant Film Camera", "79.99"),
            p("puzzle-1000", "1000-Piece Winter Village Puzzle", "19.99"),
            p("plush-bear", "Giant Holiday Plush Bear", "34.99"));

    private final String id;
    private final String displayName;
    private final BigDecimal priceFactor;
    private final String idSalt;

    /** {@code priceFactor} makes each demo store price a little differently, like real stores do. */
    public DemoProductSource(String id, String displayName, double priceFactor) {
        this.id = id;
        this.displayName = displayName;
        this.priceFactor = BigDecimal.valueOf(priceFactor);
        this.idSalt = id;
    }

    @Override public String id() { return id; }
    @Override public String displayName() { return displayName; }

    @Override
    public List<ProductOffer> search(String query, int limit) {
        String[] words = query.toLowerCase(Locale.ROOT).split("\\W+");
        return PRODUCTS.stream()
                .filter(p -> Arrays.stream(words).filter(w -> !w.isEmpty())
                        .anyMatch(w -> p.title().toLowerCase(Locale.ROOT).contains(w)))
                .limit(limit)
                .map(p -> offer(p, price(p), stableStock(p)))
                .toList();
    }

    @Override
    public Optional<ProductOffer> fetch(String productId) {
        return PRODUCTS.stream().filter(p -> p.id().equals(productId)).findFirst().map(p -> {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            BigDecimal drift = BigDecimal.valueOf(1 + rnd.nextDouble(-0.08, 0.08));
            StockStatus stock = rnd.nextDouble() < 0.8 ? StockStatus.IN_STOCK : StockStatus.OUT_OF_STOCK;
            return offer(p, price(p).multiply(drift).setScale(2, RoundingMode.HALF_UP), stock);
        });
    }

    private BigDecimal price(DemoProduct p) {
        return p.basePrice().multiply(priceFactor).setScale(2, RoundingMode.HALF_UP);
    }

    /** Same answer every search, so results don't jump around while someone is choosing. */
    private StockStatus stableStock(DemoProduct p) {
        return Math.floorMod((idSalt + p.id()).hashCode(), 5) == 0 ? StockStatus.OUT_OF_STOCK : StockStatus.IN_STOCK;
    }

    private ProductOffer offer(DemoProduct p, BigDecimal price, StockStatus stock) {
        return new ProductOffer(id, displayName, p.id(), p.title(), null, null, price, stock);
    }

    private static DemoProduct p(String id, String title, String price) {
        return new DemoProduct(id, title, new BigDecimal(price));
    }
}
