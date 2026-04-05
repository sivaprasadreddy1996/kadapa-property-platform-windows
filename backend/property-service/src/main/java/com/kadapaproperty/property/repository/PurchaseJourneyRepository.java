package com.kadapaproperty.property.repository;

import com.kadapaproperty.property.entity.PurchaseJourney;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseJourneyRepository extends JpaRepository<PurchaseJourney, String> {
    Optional<PurchaseJourney> findByPropertyIdAndBuyerId(String propertyId, String buyerId);
    List<PurchaseJourney> findByBuyerIdOrderByUpdatedAtDesc(String buyerId);
    List<PurchaseJourney> findByAgentIdOrderByUpdatedAtDesc(String agentId);
    List<PurchaseJourney> findByPropertyIdAndAgentIdOrderByUpdatedAtDesc(String propertyId, String agentId);
    List<PurchaseJourney> findByPropertyIdOrderByUpdatedAtDesc(String propertyId);
    List<PurchaseJourney> findAllByOrderByUpdatedAtDesc();
}
