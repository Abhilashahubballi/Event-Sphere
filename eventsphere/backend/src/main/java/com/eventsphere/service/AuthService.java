package com.eventsphere.service;

import com.eventsphere.domain.Role;
import com.eventsphere.domain.User;
import com.eventsphere.dto.Dtos.*;
import com.eventsphere.repo.UserRepository;
import com.eventsphere.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(r.email().trim().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password()));
        // Self-service sign-up can never create admins.
        u.setRole(r.role() == Role.ORGANIZER ? Role.ORGANIZER : Role.ATTENDEE);
        users.save(u);
        return new AuthResponse(jwt.issue(u), dto(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        return new AuthResponse(jwt.issue(u), dto(u));
    }

    private UserDto dto(User u) { return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole()); }
}
