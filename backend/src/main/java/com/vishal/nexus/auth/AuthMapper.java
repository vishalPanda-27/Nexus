package com.vishal.nexus.auth;

import com.vishal.nexus.security.*;
import com.vishal.nexus.user.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {
    private final JwtService jwt;
    public AuthMapper(JwtService jwt) { this.jwt = jwt; }
    public AuthDtos.SessionDto session(User user) {
        var roles = user.getRoles().stream().map(r -> r.getRole()).sorted().toList();
        String token = jwt.issue(user.getId(), roles);
        return new AuthDtos.SessionDto(token, jwt.expiresAt(token),
            new AuthDtos.UserDto(user.getId(), user.getDisplayName(), user.getEmail(), roles, user.isVerified(), user.isEnabled()));
    }
}
