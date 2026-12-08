package com.vishal.nexus.security;

import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Identity extracted from a verified JWT. */
public record AuthenticatedPrincipal(String subject, List<Role> roles) {

    public List<GrantedAuthority> authorities() {
        return roles.stream()
                .<GrantedAuthority>map(r -> new SimpleGrantedAuthority(r.authority()))
                .toList();
    }
}
