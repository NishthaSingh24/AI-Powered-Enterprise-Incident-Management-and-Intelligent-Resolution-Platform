
package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.enums.UserRole;

public record LoginResponse(
        String token,
        String tokenType,
        Long userId,
        String name,
        String email,
        UserRole role
) {
}
