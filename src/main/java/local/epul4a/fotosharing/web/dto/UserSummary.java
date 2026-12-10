package local.epul4a.fotosharing.web.dto;

import local.epul4a.fotosharing.domain.Role;

public record UserSummary(
        Long id,
        String username,
        String email,
        Role role,
        boolean enabled
) {
}