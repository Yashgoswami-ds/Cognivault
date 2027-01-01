
package com.cognivault.tenant.service;

import com.cognivault.tenant.dto.CreateTenantRequest;
import com.cognivault.tenant.dto.TenantResponse;
import com.cognivault.tenant.entity.Tenant;
import com.cognivault.tenant.repository.TenantRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {

        if (tenantRepository.existsBySlug(request.getSlug())) {
            throw new DuplicateTenantException("Tenant slug already exists");
        }

        Tenant tenant = new Tenant();
        tenant.setName(request.getName());
        tenant.setSlug(request.getSlug());

        return mapToResponse(tenantRepository.save(tenant));
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> getAllTenants() {

        return tenantRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TenantResponse getTenantById(Long id) {

        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found with ID: " + id));

        return mapToResponse(tenant);
    }

    @Transactional
    public TenantResponse updateTenant(Long id, CreateTenantRequest request) {

        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found with ID: " + id));

        if (tenantRepository.existsBySlug(request.getSlug())
                && !tenant.getSlug().equals(request.getSlug())) {
            throw new DuplicateTenantException("Tenant slug already exists");
        }

        tenant.setName(request.getName());
        tenant.setSlug(request.getSlug());

        return mapToResponse(tenantRepository.save(tenant));
    }

    @Transactional
    public void deleteTenant(Long id) {

        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found with ID: " + id));

        tenantRepository.delete(tenant);
    }

    private TenantResponse mapToResponse(Tenant tenant) {

        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getStatus(),
                tenant.getCreatedAt(),
                tenant.getUpDatedAt()
        );
    }
}
