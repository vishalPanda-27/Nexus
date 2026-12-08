package com.vishal.nexus.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vishal.nexus.common.*;
import com.vishal.nexus.config.CorsProperties;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;
import org.springframework.web.filter.OncePerRequestFilter;

/** Security-chain filter only, deliberately not registered as a servlet component. */
public class AuthOriginFilter extends OncePerRequestFilter {
    private final CorsProperties cors;
    private final ObjectMapper json;
    public AuthOriginFilter(CorsProperties cors, ObjectMapper json) { this.cors=cors; this.json=json; }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws IOException,ServletException {
        if (req.getRequestURI().startsWith(ApiPaths.AUTH+"/") && !"OPTIONS".equals(req.getMethod()) && !"GET".equals(req.getMethod())) {
            String origin=req.getHeader("Origin");
            if (origin==null || !cors.allowedOrigins().contains(origin)) {
                res.setStatus(403); res.setContentType("application/json");
                json.writeValue(res.getOutputStream(),ApiResponse.failure("Untrusted request origin.",
                    new ErrorDetails("UNTRUSTED_ORIGIN",403,req.getRequestURI(),Map.of()))); return;
            }
        }
        chain.doFilter(req,res);
    }
}
