package com.vishal.nexus.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vishal.nexus.config.CorsProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthSecurityTest {
    @Test void untrustedOriginIsRejected() throws Exception {
        var filter=new AuthOriginFilter(new CorsProperties(List.of("http://localhost:8080")),new ObjectMapper().findAndRegisterModules());
        var req=new MockHttpServletRequest("POST","/api/v1/auth/login"); req.addHeader("Origin","https://attacker.invalid");
        var res=new MockHttpServletResponse(); filter.doFilter(req,res,new MockFilterChain()); assertEquals(403,res.getStatus());
    }
    @Test void absentOriginIsRejectedForCookieSafety() throws Exception {
        var req=new MockHttpServletRequest("POST","/api/v1/auth/refresh"); var res=new MockHttpServletResponse();
        new AuthOriginFilter(new CorsProperties(List.of("http://localhost:8080")),new ObjectMapper().findAndRegisterModules()).doFilter(req,res,new MockFilterChain()); assertEquals(403,res.getStatus());
    }
    @Test void trustedOriginIsAllowed() throws Exception {
        var req=new MockHttpServletRequest("POST","/api/v1/auth/login"); req.addHeader("Origin","http://localhost:8080"); var chain=new MockFilterChain();
        new AuthOriginFilter(new CorsProperties(List.of("http://localhost:8080")),new ObjectMapper().findAndRegisterModules()).doFilter(req,new MockHttpServletResponse(),chain); assertNotNull(chain.getRequest());
    }
    @Test void rateLimitRejectsRequest21() throws Exception {
        var filter=new AuthRateLimitFilter(new AuthProperties("http://localhost:8080","noreply@nexus.local",false,"Lax",60,12,30,20),new ObjectMapper().findAndRegisterModules());
        for(int n=1;n<=21;n++) { var res=new MockHttpServletResponse(); filter.doFilter(new MockHttpServletRequest("POST","/api/v1/auth/login"),res,new MockFilterChain()); assertEquals(n<=20?200:429,res.getStatus()); }
    }
}
