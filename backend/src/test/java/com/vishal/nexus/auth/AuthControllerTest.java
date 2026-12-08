package com.vishal.nexus.auth;

import com.vishal.nexus.exceptions.GlobalExceptionHandler;
import java.time.Instant;
import org.junit.jupiter.api.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest {
    MockMvc mvc; AuthService service;
    @BeforeEach void setup() {
        service=mock(AuthService.class);
        mvc=MockMvcBuilders.standaloneSetup(new AuthController(service,new AuthCookieService(new AuthProperties("http://localhost:8080","noreply@nexus.local",false,"Lax",60,12,30,20))))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }
    @Test void signupValidatesInput() throws Exception { mvc.perform(post("/api/v1/auth/register").contentType("application/json").content("{}")) .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED")); verifyNoInteractions(service); }
    @Test void signupNeverReturnsSession() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType("application/json").content("{\"fullName\":\"Test User\",\"email\":\"test@example.com\",\"password\":\"SecurePassword123\",\"role\":\"EMPLOYEE\",\"termsAccepted\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data").doesNotExist()).andExpect(header().doesNotExist("Set-Cookie"));
    }
    @Test void loginIssuesHttpOnlyCookieAndNoStore() throws Exception {
        when(service.login(any())).thenReturn(new AuthDtos.IssuedSession(new AuthDtos.SessionDto("jwt",Instant.now().plusSeconds(60),null),"refresh",Instant.now().plusSeconds(3600),false));
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"email\":\"test@example.com\",\"password\":\"SecurePassword123\"}"))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(header().string("Set-Cookie",org.hamcrest.Matchers.containsString("HttpOnly")))
            .andExpect(jsonPath("$.data.accessToken").value("jwt"));
    }
    @Test void logoutClearsCookie() throws Exception { mvc.perform(post("/api/v1/auth/logout")).andExpect(status().isOk()).andExpect(header().string("Set-Cookie",org.hamcrest.Matchers.containsString("Max-Age=0"))); }
}
