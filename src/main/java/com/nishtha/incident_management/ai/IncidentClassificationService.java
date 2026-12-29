
package com.nishtha.incident_management.ai;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;

import java.util.Locale;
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
public class IncidentClassificationService {

    private static final Logger log =
            LoggerFactory.getLogger(IncidentClassificationService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String ollamaModel;

    @Autowired
    public IncidentClassificationService(
            @Qualifier("ollamaRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${ai.ollama.model:qwen2.5:3b}") String ollamaModel) {

        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.ollamaModel = ollamaModel;
    }

    public IncidentClassificationResult classify(Incident incident) {
        try {
            return classifyWithOllama(incident);
        } catch (Exception ex) {
            log.warn("Ollama classification failed. Using rule-based fallback: {}",
                    ex.getMessage());

            return classifyByRules(incident);
        }
    }

    private IncidentClassificationResult classifyWithOllama(Incident incident) {

        String prompt = buildPrompt(incident);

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

        return parseOllamaResponse(responseJson, incident);
    }

    IncidentClassificationResult parseOllamaResponse(
            String responseJson, Incident incident) {

        if (responseJson == null || responseJson.isBlank()) {
            throw new IllegalStateException("Empty response from Ollama");
        }

        try {
            JsonNode root = objectMapper.readTree(responseJson);

            String modelText = root.path("response").asString("");

            if (modelText.isBlank()) {
                throw new IllegalStateException("Missing response from Ollama");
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

            // Never allow AI to downgrade a rule-detected critical incident.
            if (fallback.getPriority() == IncidentPriority.CRITICAL) {
                result.setPriority(IncidentPriority.CRITICAL);
                result.setSeverity(IncidentSeverity.CRITICAL);
            }

            // Critical priority must always have critical severity.
            if (result.getPriority() == IncidentPriority.CRITICAL) {
                result.setSeverity(IncidentSeverity.CRITICAL);
            }

            return result;

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not parse Ollama classification response", ex);
        }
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

        if (containsAny(text, "breach", "phishing", "malware", "ransomware",
                "unauthorized", "vulnerability", "ddos", "exploit",
                "hacked", "suspicious login", "ssl", "certificate")) {
            return IncidentCategory.SECURITY;
        }

        if (containsAny(text, "database", "postgres", "postgresql", "mysql",
                "sql", "deadlock", "connection pool", "query", "replica",
                "table", "schema")) {
            return IncidentCategory.DATABASE;
        }

        if (containsAny(text, "network", "vpn", "wifi", "wi-fi", "dns",
                "firewall", "router", "switch", "latency", "packet loss",
                "internet", "502", "503", "gateway")) {
            return IncidentCategory.NETWORK;
        }

        if (containsAny(text, "login", "password", "locked out", "sso",
                "mfa", "otp", "permission", "access denied", "role",
                "account locked", "token")) {
            return IncidentCategory.ACCESS;
        }

        if (containsAny(text, "laptop", "printer", "monitor", "keyboard",
                "mouse", "hardware", "battery", "disk", "drive",
                "overheating", "usb", "webcam")) {
            return IncidentCategory.HARDWARE;
        }

        if (containsAny(text, "software", "application", "app", "crash",
                "bug", "exception", "500", "deploy", "ui", "browser",
                "portal", "api", "service")) {
            return IncidentCategory.SOFTWARE;
        }

        return IncidentCategory.OTHER;
    }

    private IncidentDepartment detectDepartment(
            String text, IncidentCategory category) {

        if (containsAny(text, "payroll", "leave", "onboarding",
                "employee", "hr ", "human resources", "attendance")) {
            return IncidentDepartment.HR;
        }

        if (containsAny(text, "invoice", "billing", "payment",
                "refund", "salary", "expense", "tax", "finance")) {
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

        if (containsAny(text,
                "production down",
                "production outage",
                "database is down",
                "database down",
                "system down",
                "service down",
                "application down",
                "completely down",
                "all users",
                "all employees",
                "all customers",
                "company-wide",
                "organization-wide",
                "entire system",
                "service unavailable",
                "data loss",
                "ransomware",
                "breach",
                "critical",
                "p0",
                "p1",
                "outage")) {

            return IncidentPriority.CRITICAL;
        }

        if (containsAny(text, "urgent", "blocked", "cannot work",
                "unable to login", "crash", "failed", "timeout",
                "broken", "high", "p2")) {
            return IncidentPriority.HIGH;
        }

        if (containsAny(text, "minor", "typo", "cosmetic",
                "feature request", "whenever", "low", "question")) {
            return IncidentPriority.LOW;
        }

        return IncidentPriority.MEDIUM;
    }

    private IncidentSeverity detectSeverity(
            String text, IncidentPriority priority) {

        if (containsAny(text, "data loss", "breach", "ransomware",
                "production down", "outage", "critical",
                "all users", "all employees", "all customers",
                "database is down", "database down",
                "system down", "service down")) {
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
                You are an enterprise IT incident classification system.

                Analyze the incident carefully and classify:
                category, department, priority, and severity.

                Return ONLY a valid JSON object.
                Do not include explanations or markdown.

                Allowed category values:
                NETWORK, SOFTWARE, HARDWARE, DATABASE, SECURITY, ACCESS, OTHER

                Allowed department values:
                IT, NETWORK, SECURITY, DATABASE, HR, FINANCE, OTHER

                Allowed priority values:
                LOW, MEDIUM, HIGH, CRITICAL

                Allowed severity values:
                LOW, MEDIUM, HIGH, CRITICAL

                STRICT PRIORITY AND SEVERITY RULES:

                1. CRITICAL:
                   - Production systems completely unavailable.
                   - Database or application completely down.
                   - All users, employees, or customers affected.
                   - Organization-wide service outage.
                   - Confirmed major data loss or security breach.
                   - Critical business operations completely interrupted.

                2. HIGH:
                   - Major functionality unavailable for a limited group.
                   - Significant disruption, but the entire service is not down.
                   - Users are blocked from important operations.

                3. MEDIUM:
                   - Partial functionality problems.
                   - Limited impact with available workarounds.

                4. LOW:
                   - Minor cosmetic issues.
                   - Small inconveniences.
                   - Non-urgent requests.

                IMPORTANT:
                - Never classify a production-wide outage as HIGH.
                - If all users are unable to access a production service,
                  priority and severity MUST both be CRITICAL.
                - If priority is CRITICAL, severity MUST also be CRITICAL.
                - Consider the actual business impact, not just keywords.

                Incident Title: %s
                Incident Description: %s

                Expected JSON format:
                {
                  "category": "DATABASE",
                  "department": "DATABASE",
                  "priority": "CRITICAL",
                  "severity": "CRITICAL"
                }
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

    private <E extends Enum<E>> E parseEnum(
            String value, Class<E> enumType, E defaultValue) {

        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        try {
            return Enum.valueOf(
                    enumType,
                    value.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            return defaultValue;
        }
    }
}
