
package com.nishtha.incident_management.ai;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.repository.IncidentRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class DuplicateIncidentDetectionService {

    private static final Logger log =
            LoggerFactory.getLogger(DuplicateIncidentDetectionService.class);

    private static final double SIMILARITY_THRESHOLD = 70.0;

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "from", "this", "that",
            "have", "has", "had", "are", "was", "were", "been",
            "being", "not", "unable", "cannot", "issue", "problem",
            "error", "failed", "failure", "working", "works",
            "system", "service", "user", "users", "company",
            "incident", "please", "when", "while", "into",
            "after", "before", "there", "their", "they",
            "connection", "access", "some", "any", "also"
    );

    private final IncidentRepository incidentRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String ollamaModel;

    public DuplicateIncidentDetectionService(
            IncidentRepository incidentRepository,
            @Qualifier("ollamaRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${ai.ollama.model:qwen2.5:3b}") String ollamaModel) {

        this.incidentRepository = incidentRepository;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.ollamaModel = ollamaModel;
    }

    public DuplicateIncidentDetectionResult detectDuplicates(Incident incident) {

        DuplicateIncidentDetectionResult result =
                new DuplicateIncidentDetectionResult();

        List<Incident> existingIncidents =
                incidentRepository.findTop50ByOrderByCreatedAtDesc();

        existingIncidents = existingIncidents.stream()
                .filter(existing ->
                        !existing.getId().equals(incident.getId()))
                .collect(Collectors.toList());

        if (existingIncidents.isEmpty()) {
            return result;
        }

        try {
            return detectWithOllama(incident, existingIncidents);
        } catch (Exception exception) {
            log.warn("AI duplicate detection failed: {}",
                    exception.getMessage());

            return result;
        }
    }

    private DuplicateIncidentDetectionResult detectWithOllama(
            Incident incident,
            List<Incident> existingIncidents) {

        String prompt = buildPrompt(incident, existingIncidents);

        Map<String, Object> requestBody = Map.of(
                "model", ollamaModel,
                "prompt", prompt,
                "stream", false,
                "format", "json",
                "options", Map.of("temperature", 0.1)
        );

        String responseJson = restClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        return parseResponse(
                responseJson,
                incident,
                existingIncidents
        );
    }

    private DuplicateIncidentDetectionResult parseResponse(
            String responseJson,
            Incident newIncident,
            List<Incident> existingIncidents) {

        if (responseJson == null || responseJson.isBlank()) {
            throw new IllegalStateException("Empty response from Ollama");
        }

        try {
            JsonNode root = objectMapper.readTree(responseJson);
            String modelText = root.path("response").asString("");

            if (modelText.isBlank()) {
                throw new IllegalStateException("Missing response from Ollama");
            }

            JsonNode matchesNode =
                    objectMapper.readTree(modelText).path("matches");

            Set<Long> validIncidentIds = existingIncidents.stream()
                    .map(Incident::getId)
                    .collect(Collectors.toSet());

            Set<Long> addedIds = new HashSet<>();

            List<DuplicateIncidentMatch> matches = new ArrayList<>();

            for (JsonNode matchNode : matchesNode) {

                Long incidentId =
                        matchNode.path("incidentId").asLong(0);

                double score =
                        matchNode.path("similarityScore").asDouble(0);

                if (!validIncidentIds.contains(incidentId)
                        || !addedIds.add(incidentId)
                        || score < SIMILARITY_THRESHOLD
                        || score > 100) {
                    continue;
                }

                Incident existing = existingIncidents.stream()
                        .filter(item -> item.getId().equals(incidentId))
                        .findFirst()
                        .orElse(null);

                if (existing == null) {
                    continue;
                }

                // Independent relevance validation.
                if (!hasMeaningfulKeywordOverlap(newIncident, existing)) {
                    log.info(
                            "Rejected unrelated duplicate suggestion for incident {}",
                            incidentId
                    );
                    continue;
                }

                DuplicateIncidentMatch match =
                        new DuplicateIncidentMatch();

                match.setIncidentId(existing.getId());
                match.setTitle(existing.getTitle());
                match.setStatus(existing.getStatus().name());
                match.setSimilarityScore(score);
                match.setReason(
                        matchNode.path("reason").asString(
                                "Similar incident details detected."
                        )
                );

                matches.add(match);
            }

            DuplicateIncidentDetectionResult result =
                    new DuplicateIncidentDetectionResult();

            result.setMatches(matches);
            result.setDuplicateFound(!matches.isEmpty());

            return result;

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not parse duplicate detection response",
                    exception
            );
        }
    }

    private boolean hasMeaningfulKeywordOverlap(
            Incident newIncident,
            Incident existingIncident) {

        Set<String> newKeywords = extractKeywords(
                newIncident.getTitle() + " " +
                        newIncident.getDescription()
        );

        Set<String> existingKeywords = extractKeywords(
                existingIncident.getTitle() + " " +
                        existingIncident.getDescription()
        );

        newKeywords.retainAll(existingKeywords);

        return !newKeywords.isEmpty();
    }

    private Set<String> extractKeywords(String text) {

        if (text == null || text.isBlank()) {
            return new HashSet<>();
        }

        return Arrays.stream(
                        text.toLowerCase(Locale.ROOT)
                                .replaceAll("[^a-z0-9 ]", " ")
                                .split("\\s+")
                )
                .filter(word -> word.length() >= 3)
                .filter(word -> !STOP_WORDS.contains(word))
                .collect(Collectors.toSet());
    }

    private String buildPrompt(
            Incident incident,
            List<Incident> existingIncidents) {

        StringBuilder candidates = new StringBuilder();

        for (Incident existing : existingIncidents) {
            candidates.append("""
                    
                    Incident ID: %s
                    Title: %s
                    Description: %s
                    
                    """.formatted(
                    existing.getId(),
                    existing.getTitle(),
                    existing.getDescription()
            ));
        }

        return """
                You are a strict enterprise IT incident duplicate detection system.

                Compare the new incident with each existing incident.

                A duplicate means BOTH incidents describe the same underlying
                technical problem, affected system, or service failure.

                STRICT RULES:

                1. Compare the actual technical issue, not just general wording.
                2. VPN incidents must not match database incidents.
                3. Network incidents must not match email incidents unless
                   the descriptions establish the same underlying failure.
                4. Sharing a department, category, priority, or generic words
                   does not establish a duplicate.
                5. Do not guess missing information.
                6. Return only genuinely related incidents.
                7. If uncertain, do not report a duplicate.
                8. Never invent incident IDs.

                Return ONLY valid JSON:

                {
                  "matches": [
                    {
                      "incidentId": 12,
                      "similarityScore": 90,
                      "reason": "Both incidents describe the same technical issue."
                    }
                  ]
                }

                If there are no genuine duplicates, return:
                {"matches": []}

                Similarity score must be between 0 and 100.

                NEW INCIDENT:
                Title: %s
                Description: %s

                EXISTING INCIDENTS:
                %s
                """.formatted(
                incident.getTitle(),
                incident.getDescription(),
                candidates
        );
    }
}
