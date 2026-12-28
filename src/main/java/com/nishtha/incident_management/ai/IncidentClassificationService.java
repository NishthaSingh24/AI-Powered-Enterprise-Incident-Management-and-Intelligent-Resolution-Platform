package com.nishtha.incident_management.ai;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Classifies an incident into category, department, priority, and severity.
 * Uses the Gemini API when {@code ai.gemini.api-key} is configured and falls back
 * to deterministic keyword rules when unconfigured or if the remote call fails.
 */
@Service
public class IncidentClassificationService {

    private static final Logger log = LoggerFactory.getLogger(IncidentClassificationService.class);
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String geminiApiKey;
    private final String geminiModel;

    @Autowired
    public IncidentClassificationService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ai.gemini.api-key:}") String geminiApiKey,
            @Value("${ai.gemini.model:gemini-2.5-flash}") String geminiModel) {
        this(
                restClientBuilder.baseUrl(GEMINI_BASE_URL).build(),
                objectMapper,
                geminiApiKey,
                geminiModel
        );
    }

    IncidentClassificationService(
            RestClient restClient,
            ObjectMapper objectMapper,
            String geminiApiKey,
            String geminiModel) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.geminiModel = (geminiModel != null && !geminiModel.isBlank())
                ? geminiModel.trim()
                : "gemini-2.5-flash";
    }

    public IncidentClassificationResult classify(Incident incident) {
        if (!geminiApiKey.isEmpty()) {
            try {
                return classifyWithGemini(incident);
            } catch (Exception ex) {
                log.warn("Gemini classification failed, falling back to rule-based classification: {}",
                        ex.getMessage());
            }
        }
        return classifyByRules(incident);
    }

    private IncidentClassificationResult classifyWithGemini(Incident incident) {
        String prompt = buildPrompt(incident);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "responseMimeType", "application/json"
                )
        );

        String responseJson = restClient.post()
                .uri("/v1beta/models/{model}:generateContent", geminiModel)
                .header("x-goog-api-key", geminiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        return parseGeminiResponse(responseJson, incident);
    }

    IncidentClassificationResult parseGeminiResponse(String responseJson, Incident incident) {
        if (responseJson == null || responseJson.isBlank()) {
            throw new IllegalStateException("Empty response from Gemini API");
        }

        JsonNode root = objectMapper.readTree(responseJson);
        String modelText = root.path("candidates")
                .path(0)
                .path("content")
                .path("parts")
                .path(0)
                .path("text")
                .asString("");

        if (modelText.isBlank()) {
            throw new IllegalStateException("Missing text payload in Gemini response");
        }

        String cleanedJson = stripMarkdownFences(modelText);
        JsonNode classification = objectMapper.readTree(cleanedJson);

        IncidentClassificationResult fallback = classifyByRules(incident);
        IncidentClassificationResult result = new IncidentClassificationResult();
        result.setCategory(parseEnum(
                classification.path("category").asString(""),
                IncidentCategory.class,
                fallback.getCategory()
        ));
        result.setDepartment(parseEnum(
                classification.path("department").asString(""),
                IncidentDepartment.class,
                fallback.getDepartment()
        ));
        result.setPriority(parseEnum(
                classification.path("priority").asString(""),
                IncidentPriority.class,
                fallback.getPriority()
        ));
        result.setSeverity(parseEnum(
                classification.path("severity").asString(""),
                IncidentSeverity.class,
                fallback.getSeverity()
        ));
        return result;
    }

    IncidentClassificationResult classifyByRules(Incident incident) {
        String text = ((incident.getTitle() != null ? incident.getTitle() : "")
                + " "
                + (incident.getDescription() != null ? incident.getDescription() : ""))
                .toLowerCase(Locale.ROOT);

        IncidentCategory category = detectCategory(text);
        IncidentDepartment department = detectDepartment(text, category);
        IncidentPriority priority = detectPriority(text);
        IncidentSeverity severity = detectSeverity(text, priority);

        IncidentClassificationResult result = new IncidentClassificationResult();
        result.setCategory(category);
        result.setDepartment(department);
        result.setPriority(priority);
        result.setSeverity(severity);
        return result;
    }

    private IncidentCategory detectCategory(String text) {
        if (containsAny(text, "breach", "phishing", "malware", "ransomware", "unauthorized",
                "vulnerability", "ddos", "exploit", "hacked", "suspicious login", "ssl", "certificate")) {
            return IncidentCategory.SECURITY;
        }
        if (containsAny(text, "database", "postgres", "postgresql", "mysql", "sql", "deadlock",
                "connection pool", "query", "replica", "table", "schema")) {
            return IncidentCategory.DATABASE;
        }
        if (containsAny(text, "network", "vpn", "wifi", "wi-fi", "dns", "firewall", "router",
                "switch", "latency", "packet loss", "internet", "502", "503", "gateway")) {
            return IncidentCategory.NETWORK;
        }
        if (containsAny(text, "login", "password", "locked out", "sso", "mfa", "otp",
                "permission", "access denied", "role", "account locked", "token")) {
            return IncidentCategory.ACCESS;
        }
        if (containsAny(text, "laptop", "printer", "monitor", "keyboard", "mouse", "hardware",
                "battery", "disk", "drive", "overheating", "usb", "webcam")) {
            return IncidentCategory.HARDWARE;
        }
        if (containsAny(text, "software", "application", "app", "crash", "bug", "exception",
                "500", "deploy", "ui", "browser", "portal", "api", "service")) {
            return IncidentCategory.SOFTWARE;
        }
        return IncidentCategory.OTHER;
    }

    private IncidentDepartment detectDepartment(String text, IncidentCategory category) {
        if (containsAny(text, "payroll", "leave", "onboarding", "employee", "hr ", "human resources", "attendance")) {
            return IncidentDepartment.HR;
        }
        if (containsAny(text, "invoice", "billing", "payment", "refund", "salary", "expense", "tax", "finance")) {
            return IncidentDepartment.FINANCE;
        }
        return switch (category) {
            case SECURITY -> IncidentDepartment.SECURITY;
            case DATABASE -> IncidentDepartment.DATABASE;
            case NETWORK -> IncidentDepartment.NETWORK;
            case SOFTWARE, HARDWARE, ACCESS -> IncidentDepartment.IT;
            case OTHER -> IncidentDepartment.OTHER;
        };
    }

    private IncidentPriority detectPriority(String text) {
        if (containsAny(text, "production down", "outage", "all users", "data loss", "ransomware",
                "breach", "critical", "p0", "p1", "system down", "completely down")) {
            return IncidentPriority.CRITICAL;
        }
        if (containsAny(text, "urgent", "blocked", "cannot work", "unable to login", "crash",
                "failed", "timeout", "broken", "high", "p2")) {
            return IncidentPriority.HIGH;
        }
        if (containsAny(text, "minor", "typo", "cosmetic", "feature request", "whenever", "low", "question")) {
            return IncidentPriority.LOW;
        }
        return IncidentPriority.MEDIUM;
    }

    private IncidentSeverity detectSeverity(String text, IncidentPriority priority) {
        if (containsAny(text, "data loss", "breach", "ransomware", "production down", "outage", "critical")) {
            return IncidentSeverity.CRITICAL;
        }
        return switch (priority) {
            case CRITICAL -> IncidentSeverity.CRITICAL;
            case HIGH -> IncidentSeverity.HIGH;
            case LOW -> IncidentSeverity.LOW;
            case MEDIUM -> IncidentSeverity.MEDIUM;
        };
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String buildPrompt(Incident incident) {
        return """
                You are an IT incident triage classifier.
                Classify the following incident and respond ONLY with a JSON object having keys:
                category, department, priority, severity.

                Allowed category values: NETWORK, SOFTWARE, HARDWARE, DATABASE, SECURITY, ACCESS, OTHER
                Allowed department values: IT, NETWORK, SECURITY, DATABASE, HR, FINANCE, OTHER
                Allowed priority values: LOW, MEDIUM, HIGH, CRITICAL
                Allowed severity values: LOW, MEDIUM, HIGH, CRITICAL

                Title: %s
                Description: %s
                """.formatted(incident.getTitle(), incident.getDescription());
    }

    private String stripMarkdownFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private <E extends Enum<E>> E parseEnum(String value, Class<E> enumType, E defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return defaultValue;
        }
    }
}
