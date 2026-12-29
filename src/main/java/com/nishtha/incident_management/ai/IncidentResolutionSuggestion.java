
package com.nishtha.incident_management.ai;

import java.util.List;

public record IncidentResolutionSuggestion(
        String possibleRootCause,
        List<String> troubleshootingSteps,
        String recommendedAction
) {
}
