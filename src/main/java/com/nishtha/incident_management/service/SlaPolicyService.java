package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.SlaPolicyRequest;
import com.nishtha.incident_management.dto.SlaPolicyResponse;
import com.nishtha.incident_management.entity.SlaPolicy;
import com.nishtha.incident_management.repository.SlaPolicyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SlaPolicyService {

    private final SlaPolicyRepository slaPolicyRepository;

    public SlaPolicyService(SlaPolicyRepository slaPolicyRepository) {
        this.slaPolicyRepository = slaPolicyRepository;
    }

    @Transactional
    public SlaPolicyResponse createPolicy(SlaPolicyRequest request) {

        if (slaPolicyRepository.findByPriority(request.getPriority()).isPresent()) {
            throw new IllegalArgumentException(
                    "An SLA policy already exists for priority: " + request.getPriority()
            );
        }

        SlaPolicy policy = new SlaPolicy();
        policy.setPriority(request.getPriority());
        policy.setResponseTimeMinutes(request.getResponseTimeMinutes());
        policy.setResolutionTimeMinutes(request.getResolutionTimeMinutes());
        policy.setEnabled(request.getEnabled());

        return mapToResponse(slaPolicyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public List<SlaPolicyResponse> getAllPolicies() {
        return slaPolicyRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SlaPolicyResponse getPolicyById(Long id) {

        SlaPolicy policy = slaPolicyRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("SLA policy not found with id: " + id)
                );

        return mapToResponse(policy);
    }

    @Transactional
    public SlaPolicyResponse updatePolicy(Long id, SlaPolicyRequest request) {

        SlaPolicy policy = slaPolicyRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("SLA policy not found with id: " + id)
                );

        slaPolicyRepository.findByPriority(request.getPriority())
                .filter(existingPolicy -> !existingPolicy.getId().equals(id))
                .ifPresent(existingPolicy -> {
                    throw new IllegalArgumentException(
                            "An SLA policy already exists for priority: " + request.getPriority()
                    );
                });

        policy.setPriority(request.getPriority());
        policy.setResponseTimeMinutes(request.getResponseTimeMinutes());
        policy.setResolutionTimeMinutes(request.getResolutionTimeMinutes());
        policy.setEnabled(request.getEnabled());

        return mapToResponse(slaPolicyRepository.save(policy));
    }

    private SlaPolicyResponse mapToResponse(SlaPolicy policy) {

        return new SlaPolicyResponse(
                policy.getId(),
                policy.getPriority(),
                policy.getResponseTimeMinutes(),
                policy.getResolutionTimeMinutes(),
                policy.getEnabled(),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }
}