package com.holidaytracker.catalog;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Searches every configured {@link ProductSource} in parallel and routes refreshes to the right one. */
@Service
public class CatalogService implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);
    private static final int PER_SOURCE_LIMIT = 10;

    private final Map<String, ProductSource> sources;
    private final Duration timeout;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public CatalogService(ObjectProvider<ProductSource> sources,
                          @Value("${app.catalog.search-timeout:PT5S}") Duration timeout) {
        this.sources = sources.orderedStream().collect(Collectors.toMap(ProductSource::id, Function.identity()));
        this.timeout = timeout;
        log.info("Product sources: {}", this.sources.keySet());
    }

    /**
     * Results from all sources, best title match first, then cheapest. A source that fails or is slower than the
     * timeout is skipped, so one bad store never breaks search.
     */
    public List<ProductOffer> search(String query) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            throw new IllegalArgumentException("Search needs at least 2 characters");
        }
        List<CompletableFuture<List<ProductOffer>>> calls = sources.values().stream()
                .map(source -> CompletableFuture.supplyAsync(() -> source.search(q, PER_SOURCE_LIMIT), executor)
                        .completeOnTimeout(List.of(), timeout.toMillis(), TimeUnit.MILLISECONDS)
                        .exceptionally(ex -> {
                            log.warn("Search failed for source {}: {}", source.id(), ex.toString());
                            return List.of();
                        }))
                .toList();

        List<ProductOffer> all = new ArrayList<>();
        calls.forEach(c -> all.addAll(c.join()));
        String[] words = q.toLowerCase(Locale.ROOT).split("\\W+");
        all.sort(Comparator.comparingInt((ProductOffer o) -> -matchScore(o.title(), words))
                .thenComparing(ProductOffer::price, Comparator.nullsLast(Comparator.naturalOrder())));
        return all;
    }

    /** Current listing for a tracked product. Unknown source is a client error; a delisted product is empty. */
    public Optional<ProductOffer> fetch(String sourceId, String productId) {
        ProductSource source = sources.get(sourceId);
        if (source == null) {
            throw new IllegalArgumentException("Unknown product source: " + sourceId);
        }
        return source.fetch(productId);
    }

    private static int matchScore(String title, String[] words) {
        String t = title.toLowerCase(Locale.ROOT);
        int score = 0;
        for (String w : words) {
            if (!w.isEmpty() && t.contains(w)) score++;
        }
        return score;
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
