package com.shipitcon.repository;

import com.shipitcon.entity.SwagItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SwagItemRepository extends JpaRepository<SwagItem, Long> {
}
