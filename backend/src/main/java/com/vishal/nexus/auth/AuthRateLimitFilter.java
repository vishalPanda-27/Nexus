package com.vishal.nexus.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vishal.nexus.common.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.filter.OncePerRequestFilter;

/** Single-instance limiter. Do not trust client-supplied forwarding headers. */
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private record Window(long minute,int count) {}
    private final Map<String,Window> windows=new HashMap<>();
    private final int limit;
    private final ObjectMapper json;
    public AuthRateLimitFilter(AuthProperties props,ObjectMapper json) { limit=props.rateLimitPerMinute(); this.json=json; }
    private synchronized boolean allowed(String ip) {
        long minute=System.currentTimeMillis()/60000;
        windows.entrySet().removeIf(e -> e.getValue().minute()!=minute);
        Window old=windows.get(ip);
        if (old==null && windows.size()>=10000) return false;
        int count=old==null?1:old.count()+1;
        windows.put(ip,new Window(minute,count)); return count<=limit;
    }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws IOException,ServletException {
        String path=req.getRequestURI();
        if ("POST".equals(req.getMethod()) && path.startsWith(ApiPaths.AUTH+"/") && !path.endsWith("/logout") && !allowed(req.getRemoteAddr())) {
            res.setStatus(429); res.setHeader("Retry-After","60"); res.setContentType("application/json");
            json.writeValue(res.getOutputStream(),ApiResponse.failure("Too many requests. Please try again shortly.",
                new ErrorDetails("RATE_LIMITED",429,path,Map.of()))); return;
        }
        chain.doFilter(req,res);
    }
}
