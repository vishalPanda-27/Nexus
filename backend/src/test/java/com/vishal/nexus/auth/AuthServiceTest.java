package com.vishal.nexus.auth;

import com.vishal.nexus.exceptions.NexusException;
import com.vishal.nexus.security.Role;
import com.vishal.nexus.user.*;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    UserRepository users; VerificationTokenRepository verification; RefreshTokenRepository refresh;
    ManagerInvitationRepository invitations; AuthMailService mail; AuthService auth;
    @BeforeEach void setup() {
        users=mock(UserRepository.class); verification=mock(VerificationTokenRepository.class);
        refresh=mock(RefreshTokenRepository.class); invitations=mock(ManagerInvitationRepository.class);
        mail=mock(AuthMailService.class);
        auth=new AuthService(users,verification,refresh,invitations,new BCryptPasswordEncoder(),mock(AuthMapper.class),mail,
            new AuthProperties("http://localhost:8080","noreply@nexus.local",false,"Lax",60,12,30,20));
    }
    AuthDtos.RegisterRequest request(Role role,String code,boolean terms) {
        return new AuthDtos.RegisterRequest("Test User","test@example.com","SecurePassword123",role,code,terms);
    }
    User user(boolean verified,boolean enabled,Role role) {
        User u=new User(); u.setId("test"); u.setEmail("test@example.com");
        u.setPasswordHash(new BCryptPasswordEncoder().encode("SecurePassword123")); u.setEnabled(enabled); u.setVerified(verified);
        UserRole r=new UserRole(); r.setUser(u); r.setRole(role); u.getRoles().add(r); return u;
    }
    @Test void publicAdminIsRejected() { assertEquals("ROLE_NOT_ALLOWED",assertThrows(NexusException.class,()->auth.register(request(Role.ADMIN,"",true))).getCode()); verifyNoInteractions(users); }
    @Test void termsAreRequired() { assertEquals("TERMS_REQUIRED",assertThrows(NexusException.class,()->auth.register(request(Role.EMPLOYEE,"",false))).getCode()); }
    @Test void employeeIsSavedUnverifiedWithProfileAndRole() {
        auth.register(request(Role.EMPLOYEE,"",true)); var cap=ArgumentCaptor.forClass(User.class); verify(users).saveAndFlush(cap.capture());
        User u=cap.getValue(); assertFalse(u.isVerified()); assertTrue(u.isEnabled()); assertEquals("Test User",u.getDisplayName());
        assertEquals(Role.EMPLOYEE,u.getRoles().iterator().next().getRole());
        assertTrue(new BCryptPasswordEncoder().matches("SecurePassword123",u.getPasswordHash())); verify(mail).verification(eq("test@example.com"),anyString());
    }
    @Test void managerNeedsServerInvitation() { assertEquals("INVALID_INVITATION",assertThrows(NexusException.class,()->auth.register(request(Role.MANAGER,"bad",true))).getCode()); }
    @Test void expiredInvitationCannotGrantManager() {
        var i=new ManagerInvitation(); i.setEmail("test@example.com"); i.setExpiresAt(Instant.now().minusSeconds(1));
        when(invitations.lockByHash(anyString())).thenReturn(Optional.of(i));
        assertThrows(NexusException.class,()->auth.register(request(Role.MANAGER,"code",true))); verify(users,never()).saveAndFlush(any());
    }
    @Test void invitationIsEmailBound() {
        var i=new ManagerInvitation(); i.setEmail("other@example.com"); i.setExpiresAt(Instant.now().plusSeconds(300));
        when(invitations.lockByHash(anyString())).thenReturn(Optional.of(i));
        assertThrows(NexusException.class,()->auth.register(request(Role.MANAGER,"code",true)));
    }
    @Test void revokedInvitationCannotGrantManager() {
        var i=new ManagerInvitation(); i.setEmail("test@example.com"); i.setExpiresAt(Instant.now().plusSeconds(300));
        i.setIssuedBy(user(true,true,Role.ADMIN)); i.setRevokedAt(Instant.now());
        when(invitations.lockByHash(anyString())).thenReturn(Optional.of(i));
        assertEquals("INVALID_INVITATION",assertThrows(NexusException.class,()->auth.register(request(Role.MANAGER,"code",true))).getCode());
        verify(users,never()).saveAndFlush(any());
    }
    @Test void validAdminInvitationIsConsumedAndManagerGranted() {
        var i=new ManagerInvitation(); i.setEmail("test@example.com"); i.setExpiresAt(Instant.now().plusSeconds(300)); i.setIssuedBy(user(true,true,Role.ADMIN));
        when(invitations.lockByHash(anyString())).thenReturn(Optional.of(i)); auth.register(request(Role.MANAGER,"code",true));
        assertNotNull(i.getConsumedAt()); var cap=ArgumentCaptor.forClass(User.class); verify(users).saveAndFlush(cap.capture());
        assertEquals(Role.MANAGER,cap.getValue().getRoles().iterator().next().getRole());
    }
    @Test void minimumPasswordIs12Characters() { assertThrows(NexusException.class,()->AuthService.checkPassword("12345678901")); assertDoesNotThrow(()->AuthService.checkPassword("123456789012")); }
    @Test void bcryptLimitIs72Bytes() { assertDoesNotThrow(()->AuthService.checkPassword("a".repeat(72))); assertThrows(NexusException.class,()->AuthService.checkPassword("é".repeat(37))); }
    @Test void unverifiedCannotLogin() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(user(false,true,Role.EMPLOYEE)));
        assertEquals("EMAIL_UNVERIFIED",assertThrows(NexusException.class,()->auth.login(new AuthDtos.LoginRequest("test@example.com","SecurePassword123",false))).getCode());
    }
    @Test void disabledCannotLogin() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(user(true,false,Role.EMPLOYEE)));
        assertEquals("ACCOUNT_DISABLED",assertThrows(NexusException.class,()->auth.login(new AuthDtos.LoginRequest("test@example.com","SecurePassword123",false))).getCode());
    }
    @Test void wrongPasswordCannotLogin() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(user(true,true,Role.EMPLOYEE)));
        assertEquals("INVALID_CREDENTIALS",assertThrows(NexusException.class,()->auth.login(new AuthDtos.LoginRequest("test@example.com","wrong",false))).getCode());
    }
    @Test void rememberMeKeeps30DayDeadline() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(user(true,true,Role.EMPLOYEE)));
        Instant before=Instant.now(); var issued=auth.login(new AuthDtos.LoginRequest("test@example.com","SecurePassword123",true));
        assertTrue(issued.persistent()); assertTrue(issued.refreshExpiresAt().isAfter(before.plusSeconds(30*86400-1)));
        assertTrue(issued.refreshExpiresAt().isBefore(Instant.now().plusSeconds(30*86400+1)));
    }
    @Test void normalSessionHas12HourDeadline() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(user(true,true,Role.EMPLOYEE)));
        Instant before=Instant.now(); var issued=auth.login(new AuthDtos.LoginRequest("test@example.com","SecurePassword123",false));
        assertFalse(issued.persistent()); assertTrue(issued.refreshExpiresAt().isAfter(before.plusSeconds(12*3600-1)));
        assertTrue(issued.refreshExpiresAt().isBefore(Instant.now().plusSeconds(12*3600+1)));
    }
    @Test void consumedRefreshRevokesFamily() {
        RefreshToken t=new RefreshToken(); t.setFamilyId("family"); t.setConsumedAt(Instant.now());
        when(refresh.lockByHash(anyString())).thenReturn(Optional.of(t)); assertThrows(NexusException.class,()->auth.refresh("token"));
        verify(refresh).revokeFamily(eq("family"),any());
    }
    @Test void consumedVerificationIsRejected() {
        VerificationToken t=new VerificationToken(); t.setConsumedAt(Instant.now());
        when(verification.lockByHash(anyString())).thenReturn(Optional.of(t)); assertThrows(NexusException.class,()->auth.verify("token"));
    }
    @Test void verificationMarksAccountAndConsumesToken() {
        VerificationToken t=new VerificationToken(); t.setExpiresAt(Instant.now().plusSeconds(60)); t.setUser(user(false,true,Role.EMPLOYEE));
        when(verification.lockByHash(anyString())).thenReturn(Optional.of(t)); auth.verify("token"); assertTrue(t.getUser().isVerified()); assertNotNull(t.getConsumedAt());
    }
    @Test void logoutRevokesFamily() { RefreshToken t=new RefreshToken(); t.setFamilyId("family"); when(refresh.lockByHash(anyString())).thenReturn(Optional.of(t)); auth.logout("token"); verify(refresh).revokeFamily(eq("family"),any()); }
}
