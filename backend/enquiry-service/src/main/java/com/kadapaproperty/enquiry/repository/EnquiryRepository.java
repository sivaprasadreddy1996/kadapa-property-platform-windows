package com.kadapaproperty.enquiry.repository;

import com.kadapaproperty.enquiry.entity.Enquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EnquiryRepository extends JpaRepository<Enquiry, String> {
    List<Enquiry> findByAgentIdOrderByCreatedAtDesc(String agentId);
    List<Enquiry> findByBuyerIdOrderByCreatedAtDesc(String buyerId);
    List<Enquiry> findByPropertyIdOrderByCreatedAtDesc(String propertyId);
    Optional<Enquiry> findByPropertyIdAndBuyerId(String propertyId, String buyerId);
    List<Enquiry> findByAgentIdAndStatus(String agentId, Enquiry.EnquiryStatus status);

    @Query("SELECT COUNT(e) FROM Enquiry e WHERE e.agentId=:agentId AND e.status='NEW'")
    long countNewByAgent(@Param("agentId") String agentId);

    @Query("SELECT e FROM Enquiry e WHERE e.agentId=:agentId ORDER BY " +
           "CASE e.status WHEN 'NEW' THEN 0 WHEN 'CONTACTED' THEN 1 WHEN 'NEGOTIATING' THEN 2 ELSE 3 END, e.createdAt DESC")
    List<Enquiry> findByAgentIdPrioritised(@Param("agentId") String agentId);
}
