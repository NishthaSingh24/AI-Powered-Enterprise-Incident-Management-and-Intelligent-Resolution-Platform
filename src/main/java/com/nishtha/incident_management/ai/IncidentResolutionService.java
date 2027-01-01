
package com.nishtha.incident_management.ai;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.dto.KnowledgeBaseEntryResponse;
import com.nishtha.incident_management.service.KnowledgeBaseService;

import java.util.List;
import java.util.Map;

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
public class IncidentResolutionService {

    private static final Logger log =
            LoggerFactory.getLogger(IncidentResolutionService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String ollamaModel;
    private final KnowledgeBaseService knowledgeBaseService;

    public IncidentResolutionService(
            @Qualifier("ollamaRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${ai.ollama.model:qwen2.5:3b}") String ollamaModel,
            KnowledgeBaseService knowledgeBaseService) {

        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.ollamaModel = ollamaModel;
        this.knowledgeBaseService = knowledgeBaseService;
    }

    public IncidentResolutionSuggestion generateSuggestion(Incident incident) {

        try {
            return generateWithOllama(incident);
        } catch (Exception ex) {
            log.error("Could not generate incident resolution suggestion", ex);

            throw new IllegalStateException(
                    "AI resolution assistance is currently unavailable."
            );
        }
    }

    private IncidentResolutionSuggestion generateWithOllama(Incident incident)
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

        String rootCause = result.path("possibleRootCause").asString("");
        String recommendedAction = result.path("recommendedAction").asString("");

        JsonNode stepsNode = result.path("troubleshootingSteps");

        if (rootCause.isBlank() || recommendedAction.isBlank()
                || !stepsNode.isArray() || stepsNode.isEmpty()) {
            throw new IllegalStateException(
                    "Ollama returned an incomplete resolution suggestion"
            );
        }

        List<String> steps = objectMapper.convertValue(
                stepsNode,
                objectMapper.getTypeFactory()
                        .constructCollectionType(List.class, String.class)
        );

        return new IncidentResolutionSuggestion(
                rootCause,
                steps,
                recommendedAction
        );
    }

    private String buildPrompt(Incident incident) {

        List<KnowledgeBaseEntryResponse> knowledgeEntries;

        if (incident.getCategory() != null
                && incident.getDepartment() != null) {

            knowledgeEntries = knowledgeBaseService
                    .getEntriesByCategoryAndDepartment(
                            incident.getCategory(),
                            incident.getDepartment()
                    );

        } else if (incident.getCategory() != null) {

            knowledgeEntries = knowledgeBaseService
                    .getEntriesByCategory(incident.getCategory());

        } else if (incident.getDepartment() != null) {

            knowledgeEntries = knowledgeBaseService
                    .getEntriesByDepartment(incident.getDepartment());

        } else {
            knowledgeEntries = knowledgeBaseService.getRecentEntries();
        }

        StringBuilder knowledgeContext = new StringBuilder();

        if (knowledgeEntries.isEmpty()) {
            knowledgeContext.append(
                    "No relevant historical resolutions are available."
            );
        } else {
            knowledgeContext.append(
                    "Historical incident resolutions for reference:\n"
            );

            knowledgeEntries.stream()
                    .limit(5)
                    .forEach(entry -> knowledgeContext.append("""
                            
                            Previous Incident: %s
                            Description: %s
                            Recorded Resolution: %s
                            """.formatted(
                            entry.title(),
                            entry.description(),
                            entry.resolution()
                    )));
        }

        return """
                You are an experienced enterprise IT support engineer.

                Analyze the following incident and suggest a safe,
                practical troubleshooting and resolution plan.

                Use relevant historical incident resolutions as references.
                They may help identify possible causes and solutions,
                but do not assume that a previous incident has the same cause.

                Return ONLY a valid JSON object.
                Do not include markdown or text outside JSON.

                Required JSON structure:
                {
                  "possibleRootCause": "A concise possible explanation",
                  "troubleshootingSteps": [
                    "First investigation step",
                    "Second investigation step",
                    "Third investigation step"
                  ],
                  "recommendedAction": "A concise recommended action"
                }

                Rules:
                1. Provide 3 to 5 practical troubleshooting steps.
                2. Consider the incident category and severity.
                3. Use historical resolutions only when relevant.
                4. Do not claim an unverified root cause is confirmed.
                5. Never invent logs, system states, or investigation results.
                6. Do not recommend destructive actions such as deleting
                   production data or dropping database tables.
                7. For critical incidents, prioritize service restoration
                   and escalation to the responsible support team.
                8. Keep the language clear and suitable for IT support teams.

                Historical Knowledge Base:
                %s

                Current Incident:

                Incident Title: %s
                Incident Description: %s
                Category: %s
                Department: %s
                Priority: %s
                Severity: %s
                Assigned Team: %s
                """.formatted(
                knowledgeContext,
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
