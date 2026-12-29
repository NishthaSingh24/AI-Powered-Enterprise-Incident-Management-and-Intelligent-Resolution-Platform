
package com.nishtha.incident_management.routing;

import com.nishtha.incident_management.enums.IncidentCategory;
import org.springframework.stereotype.Service;

@Service
public class IncidentRoutingService {

    public String assignTeam(IncidentCategory category) {

        if (category == null) {
            return "General IT Support Team";
        }

        return switch (category) {
            case DATABASE -> "Database Support Team";
            case NETWORK -> "Network Support Team";
            case SECURITY -> "Security Team";
            case SOFTWARE -> "Application Support Team";
            case HARDWARE -> "Hardware Support Team";
            case ACCESS -> "IT Support Team";
            case OTHER -> "General IT Support Team";
        };
    }
}
