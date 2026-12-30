package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface IncidentRepository extends
        JpaRepository<Incident, Long>,
        JpaSpecificationExecutor<Incident> {

    List<Incident> findTop50ByOrderByCreatedAtDesc();
}
