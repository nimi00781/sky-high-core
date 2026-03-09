package com.skyhigh.core.repository;

import com.skyhigh.core.domain.BaggageItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaggageItemRepository extends JpaRepository<BaggageItem, Long> {

    List<BaggageItem> findByCheckInSessionId(Long checkInSessionId);
}

