package com.cognivault.document.repository;

import com.cognivault.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    // Get all documents belonging to a tenant
    List<Document> findAllByTenantId(Long tenantId);

    // Get a specific document belonging to a tenant
    Optional<Document> findByIdAndTenantId(Long id, Long tenantId);

    // Check whether document belongs to a tenant
    boolean existsByIdAndTenantId(Long id, Long tenantId);

    // Delete only a tenant's own document
    void deleteByIdAndTenantId(Long id, Long tenantId);

}