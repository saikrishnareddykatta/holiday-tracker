package com.holidaytracker.catalog;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Two fake stores so multi-store search works before any real source is connected. Turn off with app.catalog.demo.enabled=false. */
@Configuration
@ConditionalOnProperty(name = "app.catalog.demo.enabled", havingValue = "true", matchIfMissing = true)
class DemoCatalogConfig {

    @Bean
    ProductSource demoStoreA() {
        return new DemoProductSource("demo-a", "Demo Store A", 1.00);
    }

    @Bean
    ProductSource demoStoreB() {
        return new DemoProductSource("demo-b", "Demo Store B", 0.94);
    }
}
