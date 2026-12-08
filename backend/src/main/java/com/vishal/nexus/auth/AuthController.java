package com.vishal.nexus.auth;

import com.vishal.nexus.common.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping(ApiPaths.AUTH)
public class AuthController {
    private final AuthService auth;
    private final AuthCookieService cookies;
    public AuthController(AuthService auth, AuthCookieService cookies) { this.auth=auth; this.cookies=cookies; }
    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        auth.register(request); return ApiResponse.success("Account created. Check your email to verify your account.",null);
    }
    @PostMapping("/verify")
    public ApiResponse<Void> verify(@Valid @RequestBody AuthDtos.TokenRequest request) {
        auth.verify(request.token()); return ApiResponse.success("Email verified. You can now sign in.",null);
    }
    @PostMapping("/resend-verification")
    public ApiResponse<Void> resend(@Valid @RequestBody AuthDtos.EmailRequest request) {
        auth.resend(request.email()); return ApiResponse.success("If the account is eligible, a verification email will be sent.",null);
    }
    @PostMapping("/login")
    public ApiResponse<AuthDtos.SessionDto> login(@Valid @RequestBody AuthDtos.LoginRequest request, HttpServletResponse response) {
        var issued=auth.login(request); response.addHeader(HttpHeaders.SET_COOKIE,cookies.issue(issued));
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store"); return ApiResponse.success(issued.session());
    }
    @PostMapping("/refresh")
    public ApiResponse<AuthDtos.SessionDto> refresh(@CookieValue(name=AuthCookieService.NAME,required=false) String token, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE,cookies.clear());
        var issued=auth.refresh(token); response.setHeader(HttpHeaders.SET_COOKIE,cookies.issue(issued));
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store"); return ApiResponse.success(issued.session());
    }
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@CookieValue(name=AuthCookieService.NAME,required=false) String token, HttpServletResponse response) {
        auth.logout(token); response.addHeader(HttpHeaders.SET_COOKIE,cookies.clear()); return ApiResponse.success("Signed out.",null);
    }
}
