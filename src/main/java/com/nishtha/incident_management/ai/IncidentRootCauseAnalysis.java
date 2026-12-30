
package com.nishtha.incident_management.ai;

import java.util.List;

public class IncidentRootCauseAnalysis {

    private String probableRootCause;
    private List<String> contributingFactors;
    private String impactAnalysis;
    private List<String> investigationSteps;
    private String confidenceLevel;

    public IncidentRootCauseAnalysis() {
    }

    public IncidentRootCauseAnalysis(
            String probableRootCause,
            List<String> contributingFactors,
            String impactAnalysis,
            List<String> investigationSteps,
            String confidenceLevel) {

        this.probableRootCause = probableRootCause;
        this.contributingFactors = contributingFactors;
        this.impactAnalysis = impactAnalysis;
        this.investigationSteps = investigationSteps;
        this.confidenceLevel = confidenceLevel;
    }

    public String getProbableRootCause() {
        return probableRootCause;
    }

    public void setProbableRootCause(String probableRootCause) {
        this.probableRootCause = probableRootCause;
    }

    public List<String> getContributingFactors() {
        return contributingFactors;
    }

    public void setContributingFactors(List<String> contributingFactors) {
        this.contributingFactors = contributingFactors;
    }

    public String getImpactAnalysis() {
        return impactAnalysis;
    }

    public void setImpactAnalysis(String impactAnalysis) {
        this.impactAnalysis = impactAnalysis;
    }

    public List<String> getInvestigationSteps() {
        return investigationSteps;
    }

    public void setInvestigationSteps(List<String> investigationSteps) {
        this.investigationSteps = investigationSteps;
    }

    public String getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(String confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }
}
