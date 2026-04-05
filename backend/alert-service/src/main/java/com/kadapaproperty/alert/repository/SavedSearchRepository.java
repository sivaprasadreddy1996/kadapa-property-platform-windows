package com.kadapaproperty.alert.repository;

import com.kadapaproperty.alert.entity.SavedSearch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SavedSearchRepository extends JpaRepository<SavedSearch, String> {
    List<SavedSearch> findByBuyerIdOrderByCreatedAtDesc(String buyerId);
    List<SavedSearch> findByActive(boolean active);
}
