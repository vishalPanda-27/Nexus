package com.vishal.nexus.auth;

import com.vishal.nexus.exceptions.NexusException;
import com.vishal.nexus.security.Role;
import com.vishal.nexus.user.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final VerificationTokenRepository verification;
    private final RefreshTokenRepository refresh;
    private final ManagerInvitationRepository invitations;
    private final PasswordEncoder passwords;
    private final AuthMapper mapper;
    private final AuthMailService mail;
    private final AuthProperties props;
    private final String dummyHash;
    public AuthService(UserRepository users, VerificationTokenRepository verification, RefreshTokenRepository refresh,
        ManagerInvitationRepository invitations, PasswordEncoder passwords, AuthMapper mapper, AuthMailService mail, AuthProperties props) {
        this.users=users; this.verification=verification; this.refresh=refresh; this.invitations=invitations;
        this.passwords=passwords; this.mapper=mapper; this.mail=mail; this.props=props;
        dummyHash=passwords.encode(UUID.randomUUID().toString());
    }
    @Transactional
    public void register(AuthDtos.RegisterRequest request) {
        if (request.role()!=Role.EMPLOYEE && request.role()!=Role.MANAGER)
            throw failure(HttpStatus.FORBIDDEN,"ROLE_NOT_ALLOWED","Public administrator registration is not allowed.");
        if (!request.termsAccepted()) throw failure(HttpStatus.BAD_REQUEST,"TERMS_REQUIRED","Accept the terms to continue.");
        checkPassword(request.password());
        String email=normalize(request.email());
        if (users.findByEmail(email).isPresent()) throw failure(HttpStatus.CONFLICT,"ACCOUNT_EXISTS","Unable to register this email. Try signing in or requesting verification.");
        if (request.role()==Role.MANAGER) {
            var invitation=invitations.lockByHash(hash(Objects.requireNonNullElse(request.invitationCode(),"")))
                .orElseThrow(() -> failure(HttpStatus.FORBIDDEN,"INVALID_INVITATION","A valid manager invitation is required."));
            if (invitation.getConsumedAt()!=null || invitation.getRevokedAt()!=null || !invitation.getExpiresAt().isAfter(Instant.now())
                || !email.equals(invitation.getEmail()) || !invitation.getIssuedBy().isEnabled()
                || !invitation.getIssuedBy().isVerified() || invitation.getIssuedBy().getRoles().stream().noneMatch(r -> r.getRole()==Role.ADMIN))
                throw failure(HttpStatus.FORBIDDEN,"INVALID_INVITATION","A valid manager invitation is required.");
            invitation.setConsumedAt(Instant.now());
        }
        User user=new User(); user.setId(UUID.randomUUID().toString()); user.setEmail(email);
        user.setDisplayName(request.fullName().trim()); user.setPasswordHash(passwords.encode(request.password()));
        user.setEnabled(true); user.setVerified(false); user.setCreatedAt(Instant.now());
        UserRole role=new UserRole(); role.setId(UUID.randomUUID().toString()); role.setUser(user); role.setRole(request.role());
        user.getRoles().add(role);
        try { users.saveAndFlush(user); } catch (DataIntegrityViolationException ex) {
            throw failure(HttpStatus.CONFLICT,"ACCOUNT_EXISTS","Unable to register this email. Try signing in or requesting verification.");
        }
        sendVerification(user);
    }
    @Transactional
    public void verify(String raw) {
        var token=verification.lockByHash(hash(raw)).orElseThrow(AuthService::invalidVerification);
        if (token.getConsumedAt()!=null || !token.getExpiresAt().isAfter(Instant.now())) throw invalidVerification();
        token.setConsumedAt(Instant.now()); token.getUser().setVerified(true);
    }
    @Transactional
    public void resend(String email) {
        users.findByEmail(normalize(email)).filter(u -> !u.isVerified() && u.isEnabled()).ifPresent(this::sendVerification);
    }
    private void sendVerification(User user) {
        String raw=randomToken();
        var token=new VerificationToken(); token.setId(UUID.randomUUID().toString()); token.setUser(user);
        token.setTokenHash(hash(raw)); token.setExpiresAt(Instant.now().plus(Duration.ofMinutes(props.verificationMinutes())));
        verification.saveAndFlush(token);
        try { mail.verification(user.getEmail(),raw); } catch (MailException ex) {
            throw failure(HttpStatus.SERVICE_UNAVAILABLE,"EMAIL_UNAVAILABLE","Verification email could not be sent. Please try again later.");
        }
    }
    @Transactional
    public AuthDtos.IssuedSession login(AuthDtos.LoginRequest request) {
        User user=users.findByEmail(normalize(request.email())).orElse(null);
        boolean valid=request.password().getBytes(StandardCharsets.UTF_8).length<=72
            && passwords.matches(request.password(),user==null ? dummyHash : user.getPasswordHash());
        if (user==null || !valid) throw failure(HttpStatus.UNAUTHORIZED,"INVALID_CREDENTIALS","Email or password is incorrect.");
        eligible(user);
        Instant expiry=Instant.now().plus(request.rememberMe()?Duration.ofDays(props.rememberDays()):Duration.ofHours(props.refreshHours()));
        return issue(user,UUID.randomUUID().toString(),expiry,request.rememberMe());
    }
    @Transactional(noRollbackFor=NexusException.class)
    public AuthDtos.IssuedSession refresh(String raw) {
        if (raw==null || raw.isBlank()) throw invalidSession();
        var old=refresh.lockByHash(hash(raw)).orElseThrow(AuthService::invalidSession);
        if (old.getConsumedAt()!=null || old.getRevokedAt()!=null) {
            refresh.revokeFamily(old.getFamilyId(),Instant.now()); throw invalidSession();
        }
        if (!old.getExpiresAt().isAfter(Instant.now())) { old.setRevokedAt(Instant.now()); throw invalidSession(); }
        eligible(old.getUser()); old.setConsumedAt(Instant.now()); refresh.flush();
        return issue(old.getUser(),old.getFamilyId(),old.getExpiresAt(),old.isPersistent());
    }
    @Transactional
    public void logout(String raw) {
        if (raw!=null && !raw.isBlank()) refresh.lockByHash(hash(raw)).ifPresent(t -> refresh.revokeFamily(t.getFamilyId(),Instant.now()));
    }
    private AuthDtos.IssuedSession issue(User user,String family,Instant expires,boolean persistent) {
        String raw=randomToken(); var token=new RefreshToken(); token.setId(UUID.randomUUID().toString());
        token.setUser(user); token.setFamilyId(family); token.setTokenHash(hash(raw)); token.setExpiresAt(expires); token.setPersistent(persistent);
        refresh.save(token); return new AuthDtos.IssuedSession(mapper.session(user),raw,expires,persistent);
    }
    private static void eligible(User user) {
        if (!user.isEnabled()) throw failure(HttpStatus.FORBIDDEN,"ACCOUNT_DISABLED","This account is disabled.");
        if (!user.isVerified()) throw failure(HttpStatus.FORBIDDEN,"EMAIL_UNVERIFIED","Verify your email before signing in.");
        if (user.getRoles().isEmpty()) throw failure(HttpStatus.FORBIDDEN,"NO_ROLE","This account has no authorized role.");
    }
    public static void checkPassword(String password) {
        if (password.length()<12 || password.length()>72 || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw failure(HttpStatus.BAD_REQUEST,"INVALID_PASSWORD","Use at least 12 characters and no more than 72 UTF-8 bytes.");
    }
    public static String hash(String raw) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    private static String randomToken() { byte[] bytes=new byte[32]; new SecureRandom().nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private static NexusException invalidSession() { return failure(HttpStatus.UNAUTHORIZED,"INVALID_SESSION","Your session has expired. Sign in again."); }
    private static NexusException invalidVerification() { return failure(HttpStatus.BAD_REQUEST,"INVALID_VERIFICATION","This verification link is invalid or expired."); }
    private static NexusException failure(HttpStatus status,String code,String message) { return new NexusException(status,code,message); }
}
