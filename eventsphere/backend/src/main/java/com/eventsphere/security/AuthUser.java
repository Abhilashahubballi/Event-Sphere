package com.eventsphere.security;

import com.eventsphere.domain.Role;

public record AuthUser(Long id, String email, Role role) {
    public boolean isAdmin() { return role == Role.ADMIN; }
}
