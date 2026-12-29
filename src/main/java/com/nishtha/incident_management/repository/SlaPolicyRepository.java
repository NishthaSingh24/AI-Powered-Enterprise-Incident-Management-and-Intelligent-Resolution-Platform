
package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.SlaPolicy;
import com.nishtha.incident_management.enums.IncidentPriority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPolicyRepository
        extends JpaRepository<SlaPolicy, Long> {

    Optional<SlaPolicy> findByPriority(IncidentPriority priority);
}
