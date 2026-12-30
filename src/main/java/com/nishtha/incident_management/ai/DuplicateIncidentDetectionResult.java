
package com.nishtha.incident_management.ai;

import java.util.ArrayList;
import java.util.List;

public class DuplicateIncidentDetectionResult {

    private boolean duplicateFound;
    private List<DuplicateIncidentMatch> matches = new ArrayList<>();

    public boolean isDuplicateFound() {
        return duplicateFound;
    }

    public void setDuplicateFound(boolean duplicateFound) {
        this.duplicateFound = duplicateFound;
    }

    public List<DuplicateIncidentMatch> getMatches() {
        return matches;
    }

    public void setMatches(List<DuplicateIncidentMatch> matches) {
        this.matches = matches;
    }
}
