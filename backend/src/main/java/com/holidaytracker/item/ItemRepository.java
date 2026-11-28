package com.holidaytracker.item;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    /** Items whose price and stock come from a store, i.e. the ones the price checker refreshes. */
    @Query("select i.id from Item i where i.source is not null order by i.id")
    List<Long> findLinkedIds();
}
