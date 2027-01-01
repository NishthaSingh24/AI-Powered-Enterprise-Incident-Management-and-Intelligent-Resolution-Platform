
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.KnowledgeBaseEntryResponse;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.KnowledgeBaseEntry;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.repository.KnowledgeBaseRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class KnowledgeBaseService {

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    public KnowledgeBaseService(
            KnowledgeBaseRepository knowledgeBaseRepository) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
    }

    @Transactional
    public void saveResolvedIncident(Incident incident) {

        if (incident.getResolutionNotes() == null
                || incident.getResolutionNotes().isBlank()) {
            return;
        }

        KnowledgeBaseEntry entry = knowledgeBaseRepository
                .findByIncident_Id(incident.getId())
                .orElseGet(KnowledgeBaseEntry::new);

        entry.setIncident(incident);
        entry.setTitle(incident.getTitle());
        entry.setDescription(incident.getDescription());
        entry.setCategory(incident.getCategory());
        entry.setDepartment(incident.getDepartment());
        entry.setResolution(incident.getResolutionNotes().trim());

        knowledgeBaseRepository.save(entry);
    }

    @Transactional
    public void removeIncidentKnowledge(Long incidentId) {

        knowledgeBaseRepository.findByIncident_Id(incidentId)
                .ifPresent(knowledgeBaseRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseEntryResponse> getAllEntries() {

        return knowledgeBaseRepository.findAll()
                .stream()
                .map(KnowledgeBaseEntryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseEntryResponse> getEntriesByCategory(
            IncidentCategory category) {

        return knowledgeBaseRepository
                .findTop20ByCategoryOrderByUpdatedAtDesc(category)
                .stream()
                .map(KnowledgeBaseEntryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseEntryResponse> getEntriesByDepartment(
            IncidentDepartment department) {

        return knowledgeBaseRepository
                .findTop20ByDepartmentOrderByUpdatedAtDesc(department)
                .stream()
                .map(KnowledgeBaseEntryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseEntryResponse> getEntriesByCategoryAndDepartment(
            IncidentCategory category,
            IncidentDepartment department) {

        return knowledgeBaseRepository
                .findTop20ByCategoryAndDepartmentOrderByUpdatedAtDesc(
                        category, department)
                .stream()
                .map(KnowledgeBaseEntryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseEntryResponse> getRecentEntries() {

        return knowledgeBaseRepository
                .findTop20ByOrderByUpdatedAtDesc()
                .stream()
                .map(KnowledgeBaseEntryResponse::from)
                .toList();
    }
}
