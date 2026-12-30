
package com.nishtha.incident_management.ai;

import com.nishtha.incident_management.entity.Incident;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class IncidentRootCauseAnalysisService {

    private static final Logger log =
            LoggerFactory.getLogger(IncidentRootCauseAnalysisService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String ollamaModel;

    @Autowired
    public IncidentRootCauseAnalysisService(
            @Qualifier("ollamaRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${ai.ollama.model:qwen2.5:3b}") String ollamaModel) {

        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.ollamaModel = ollamaModel;
    }

    public IncidentRootCauseAnalysis analyzeIncident(Incident incident) {

        try {
            return analyzeWithOllama(incident);
        } catch (Exception ex) {
            log.error("Could not perform incident root cause analysis", ex);

            throw new IllegalStateException(
                    "AI root cause analysis is currently unavailable."
            );
        }
    }

    private IncidentRootCauseAnalysis analyzeWithOllama(Incident incident)
            throws Exception {

        String prompt = buildPrompt(incident);

        Map<String, Object> requestBody = Map.of(
                "model", ollamaModel,
                "prompt", prompt,
                "stream", false,
                "format", "json",
                "options", Map.of("temperature", 0.2)
        );

        String responseJson = restClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        if (responseJson == null || responseJson.isBlank()) {
            throw new IllegalStateException("Empty response from Ollama");
        }

        JsonNode root = objectMapper.readTree(responseJson);

        String modelText = root.path("response").asString("");

        if (modelText.isBlank()) {
            throw new IllegalStateException("Missing response from Ollama");
        }

        JsonNode result = objectMapper.readTree(modelText);

        String probableRootCause =
                result.path("probableRootCause").asString("");

        String impactAnalysis =
                result.path("impactAnalysis").asString("");

        String confidenceLevel =
                result.path("confidenceLevel").asString("");

        List<String> contributingFactors = readStringList(
                result.path("contributingFactors")
        );

        List<String> investigationSteps = readStringList(
                result.path("investigationSteps")
        );

        if (probableRootCause.isBlank()
                || impactAnalysis.isBlank()
                || confidenceLevel.isBlank()
                || contributingFactors.isEmpty()
                || investigationSteps.isEmpty()) {

            throw new IllegalStateException(
                    "Ollama returned an incomplete root cause analysis"
            );
        }

        return new IncidentRootCauseAnalysis(
                probableRootCause,
                contributingFactors,
                impactAnalysis,
                investigationSteps,
                confidenceLevel
        );
    }

    private List<String> readStringList(JsonNode node) {

        if (!node.isArray()) {
            return List.of();
        }

        return objectMapper.convertValue(
                node,
                objectMapper.getTypeFactory()
                        .constructCollectionType(List.class, String.class)
        );
    }

    private String buildPrompt(Incident incident) {

        return """
                You are an experienced enterprise IT root cause analyst.

                Analyze the following incident and identify its probable
                underlying technical cause.

                Return ONLY a valid JSON object.
                Do not include markdown or text outside JSON.

                Required JSON structure:

                {
                  "probableRootCause": "Probable underlying cause",
                  "contributingFactors": [
                    "Possible contributing factor 1",
                    "Possible contributing factor 2"
                  ],
                  "impactAnalysis": "Potential business and technical impact",
                  "investigationSteps": [
                    "Investigation step 1",
                    "Investigation step 2",
                    "Investigation step 3"
                  ],
                  "confidenceLevel": "LOW, MEDIUM, or HIGH"
                }

                Rules:
                1. Distinguish probable causes from confirmed causes.
                2. Never invent logs, monitoring results, or system states.
                3. Base the analysis only on the supplied incident information.
                4. If information is insufficient, explicitly mention uncertainty.
                5. Provide 2 to 4 contributing factors.
                6. Provide 3 to 5 practical investigation steps.
                7. Do not recommend destructive production changes.
                8. Consider priority, severity, category, and department.
                9. Use HIGH confidence only when the supplied evidence strongly
                   supports the probable cause.
                10. Keep recommendations practical for enterprise IT teams.

                Incident Title: %s
                Incident Description: %s
                Category: %s
                Department: %s
                Priority: %s
                Severity: %s
                Assigned Team: %s
                """.formatted(
                incident.getTitle(),
                incident.getDescription(),
                incident.getCategory(),
                incident.getDepartment(),
                incident.getPriority(),
                incident.getSeverity(),
                incident.getAssignedTeam()
        );
    }
}
