
package com.nishtha.incident_management.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;

class IncidentClassificationServiceTest {

    private IncidentClassificationService classificationService;

    @BeforeEach
    void setUp() {
        classificationService = new IncidentClassificationService(
                RestClient.create(),
                new ObjectMapper(),
                "qwen2.5:3b"
        );
    }

    @Test
    void classifyDatabaseProductionOutageByRules() {

        Incident incident = incident(
                "Production database outage",
                "PostgreSQL connection pool exhausted and system down for all users"
        );

        IncidentClassificationResult result =
                classificationService.classifyByRules(incident);

        assertEquals(IncidentCategory.DATABASE, result.getCategory());
        assertEquals(IncidentDepartment.DATABASE, result.getDepartment());
        assertEquals(IncidentPriority.CRITICAL, result.getPriority());
        assertEquals(IncidentSeverity.CRITICAL, result.getSeverity());
    }

    @Test
    void classifySecurityIncidentByRules() {

        Incident incident = incident(
                "Suspected phishing breach",
                "Unauthorized login attempt detected on admin account"
        );

        IncidentClassificationResult result =
                classificationService.classifyByRules(incident);

        assertEquals(IncidentCategory.SECURITY, result.getCategory());
        assertEquals(IncidentDepartment.SECURITY, result.getDepartment());
        assertEquals(IncidentPriority.CRITICAL, result.getPriority());
        assertEquals(IncidentSeverity.CRITICAL, result.getSeverity());
    }

    @Test
    void classifyFinanceSoftwareIssueByRules() {

        Incident incident = incident(
                "Invoice portal crash",
                "Billing application throws 500 error when exporting payment report"
        );

        IncidentClassificationResult result =
                classificationService.classifyByRules(incident);

        assertEquals(IncidentCategory.SOFTWARE, result.getCategory());
        assertEquals(IncidentDepartment.FINANCE, result.getDepartment());
        assertEquals(IncidentPriority.HIGH, result.getPriority());
        assertEquals(IncidentSeverity.HIGH, result.getSeverity());
    }

    @Test
    void parseOllamaResponseWithValidClassification() {

        Incident incident = incident(
                "VPN timeout",
                "Users cannot connect to corporate VPN"
        );

        String ollamaResponse = """
                {
                  "response": "{\\"category\\":\\"NETWORK\\",\\"department\\":\\"NETWORK\\",\\"priority\\":\\"HIGH\\",\\"severity\\":\\"HIGH\\"}"
                }
                """;

        IncidentClassificationResult result =
                classificationService.parseOllamaResponse(
                        ollamaResponse, incident);

        assertEquals(IncidentCategory.NETWORK, result.getCategory());
        assertEquals(IncidentDepartment.NETWORK, result.getDepartment());
        assertEquals(IncidentPriority.HIGH, result.getPriority());
        assertEquals(IncidentSeverity.HIGH, result.getSeverity());
    }

    @Test
    void parseOllamaResponseUsesRuleFallbackForInvalidEnum() {

        Incident incident = incident(
                "VPN timeout",
                "Users cannot connect to corporate VPN"
        );

        String ollamaResponse = """
                {
                  "response": "{\\"category\\":\\"NETWORK\\",\\"department\\":\\"INVALID_DEPT\\",\\"priority\\":\\"HIGH\\",\\"severity\\":\\"HIGH\\"}"
                }
                """;

        IncidentClassificationResult result =
                classificationService.parseOllamaResponse(
                        ollamaResponse, incident);

        assertEquals(IncidentCategory.NETWORK, result.getCategory());
        assertEquals(IncidentDepartment.NETWORK, result.getDepartment());
        assertEquals(IncidentPriority.HIGH, result.getPriority());
        assertEquals(IncidentSeverity.HIGH, result.getSeverity());
    }

    private Incident incident(String title, String description) {

        Incident incident = new Incident();
        incident.setTitle(title);
        incident.setDescription(description);

        return incident;
    }
}
