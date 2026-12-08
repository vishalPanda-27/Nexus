package com.vishal.nexus.administration;

import com.vishal.nexus.auth.*;
import com.vishal.nexus.exceptions.NexusException;
import com.vishal.nexus.security.Role;
import com.vishal.nexus.user.*;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @PreAuthorize("hasRole('ADMIN')")
public class AdminService {
    private final AdminInvitationRepository invitations;
    private final AdminUserRepository directory;
    private final UserRepository users;
    private final AdminAuditRepository audits;
    private final AdminWriteLimiter limiter;
    public AdminService(AdminInvitationRepository invitations, AdminUserRepository directory,
        UserRepository users, AdminAuditRepository audits, AdminWriteLimiter limiter) {
        this.invitations = invitations; this.directory = directory; this.users = users;
        this.audits = audits; this.limiter = limiter;
    }

    @Transactional
    public AdminDtos.IssuedInvitation issue(String actor, AdminDtos.InviteRequest request) {
        limiter.check(actor);
        if (request.expiresInHours() == null || !Set.of(24, 72, 168).contains(request.expiresInHours()))
            throw fail(HttpStatus.BAD_REQUEST, "INVALID_EXPIRY", "Choose 24 hours, 3 days or 7 days.");
        var issuer = users.findById(actor).filter(u -> u.isEnabled() && u.isVerified()
            && u.getRoles().stream().anyMatch(r -> r.getRole() == Role.ADMIN))
            .orElseThrow(() -> fail(HttpStatus.FORBIDDEN, "FORBIDDEN", "An active administrator is required."));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent())
            throw fail(HttpStatus.CONFLICT, "ACCOUNT_EXISTS", "This email already has an account.");
        byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now(); var invitation = new ManagerInvitation();
        invitation.setId(UUID.randomUUID().toString()); invitation.setEmail(email);
        invitation.setIssuedBy(issuer); invitation.setCreatedAt(now);
        invitation.setExpiresAt(now.plus(Duration.ofHours(request.expiresInHours())));
        invitation.setTokenHash(AuthService.hash(code)); invitations.saveAndFlush(invitation);
        audit(actor, invitation.getId(), "INVITATION_CREATED", now);
        return new AdminDtos.IssuedInvitation(summary(invitation, now), code);
    }

    @Transactional
    public AdminDtos.InvitationSummary revoke(String actor, String id) {
        limiter.check(actor);
        // This must be the first database read in this transaction.
        var invitation = invitations.lockById(id)
            .orElseThrow(() -> fail(HttpStatus.NOT_FOUND, "NOT_FOUND", "Invitation not found."));
        Instant now = Instant.now();
        if (invitation.getRevokedAt() != null) return summary(invitation, now);
        if (invitation.getConsumedAt() != null || !invitation.getExpiresAt().isAfter(now))
            throw fail(HttpStatus.CONFLICT, "INVITATION_NOT_PENDING", "Only pending invitations can be revoked.");
        invitation.setRevokedAt(now);
        audit(actor, invitation.getId(), "INVITATION_REVOKED", now);
        return summary(invitation, now);
    }

    @Transactional(readOnly = true)
    public AdminDtos.Page<AdminDtos.InvitationSummary> invitations(String search, String status, int page, int size) {
        var paging = paging(page, size); String pattern = pattern(search);
        var filter = filter(AdminDtos.InvitationStatus.class, status); Instant now = Instant.now();
        Specification<ManagerInvitation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (pattern != null) predicates.add(cb.like(cb.lower(root.get("email")), pattern, '!'));
            if (filter != null) predicates.add(switch (filter) {
                case CONSUMED -> cb.isNotNull(root.get("consumedAt"));
                case REVOKED -> cb.and(cb.isNull(root.get("consumedAt")), cb.isNotNull(root.get("revokedAt")));
                case EXPIRED -> cb.and(cb.isNull(root.get("consumedAt")), cb.isNull(root.get("revokedAt")), cb.lessThanOrEqualTo(root.get("expiresAt"), now));
                case PENDING -> cb.and(cb.isNull(root.get("consumedAt")), cb.isNull(root.get("revokedAt")), cb.greaterThan(root.get("expiresAt"), now));
            });
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        var result = invitations.findAll(spec, paging);
        return new AdminDtos.Page<>(result.getContent().stream().map(i -> summary(i, now)).toList(), page, size,
            result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminDtos.Page<AdminDtos.UserSummary> users(String search, String role, String status, int page, int size) {
        var paging = paging(page, size); String pattern = pattern(search);
        var roleFilter = filter(Role.class, role); var statusFilter = filter(AdminDtos.AccountStatus.class, status);
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (pattern != null) predicates.add(cb.or(cb.like(cb.lower(root.get("email")), pattern, '!'),
                cb.like(cb.lower(root.get("displayName")), pattern, '!')));
            if (roleFilter != null) {
                var sub = query.subquery(String.class); var r = sub.from(UserRole.class);
                sub.select(r.get("id")).where(cb.equal(r.get("user"), root), cb.equal(r.get("role"), roleFilter));
                predicates.add(cb.exists(sub));
            }
            if (statusFilter != null) predicates.add(switch (statusFilter) {
                case DISABLED -> cb.isFalse(root.get("enabled"));
                case ACTIVE -> cb.and(cb.isTrue(root.get("enabled")), cb.isTrue(root.get("verified")));
                case PENDING_VERIFICATION -> cb.and(cb.isTrue(root.get("enabled")), cb.isFalse(root.get("verified")));
            });
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        var result = directory.findAll(spec, paging);
        var items = result.getContent().stream().map(u -> new AdminDtos.UserSummary(u.getId(), u.getDisplayName(), u.getEmail(),
            u.getRoles().stream().map(UserRole::getRole).sorted().toList(), !u.isEnabled() ? AdminDtos.AccountStatus.DISABLED
                : u.isVerified() ? AdminDtos.AccountStatus.ACTIVE : AdminDtos.AccountStatus.PENDING_VERIFICATION, u.getCreatedAt())).toList();
        return new AdminDtos.Page<>(items, page, size, result.getTotalElements(), result.getTotalPages());
    }

    private void audit(String actor, String invitation, String action, Instant now) {
        var audit = new AdminAudit(); audit.setId(UUID.randomUUID().toString()); audit.setActorId(actor);
        audit.setInvitationId(invitation); audit.setAction(action); audit.setOccurredAt(now); audits.save(audit);
    }
    static AdminDtos.InvitationStatus status(ManagerInvitation i, Instant now) {
        if (i.getConsumedAt() != null) return AdminDtos.InvitationStatus.CONSUMED;
        if (i.getRevokedAt() != null) return AdminDtos.InvitationStatus.REVOKED;
        return i.getExpiresAt().isAfter(now) ? AdminDtos.InvitationStatus.PENDING : AdminDtos.InvitationStatus.EXPIRED;
    }
    private static AdminDtos.InvitationSummary summary(ManagerInvitation i, Instant now) {
        return new AdminDtos.InvitationSummary(i.getId(), i.getEmail(), status(i, now), i.getIssuedBy().getId(),
            i.getCreatedAt(), i.getExpiresAt(), i.getConsumedAt());
    }
    private static PageRequest paging(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 100)
            throw fail(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Use page 0–100000 and size 1–100.");
        return PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }
    private static String pattern(String search) {
        if (search == null || search.isBlank()) return null;
        if (search.length() > 254) throw fail(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", "Search must not exceed 254 characters.");
        return "%" + search.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
    private static <E extends Enum<E>> E filter(Class<E> type, String value) {
        if (value == null || value.equals("ALL")) return null;
        try { return Enum.valueOf(type, value); }
        catch (IllegalArgumentException ex) { throw fail(HttpStatus.BAD_REQUEST, "INVALID_FILTER", "Unknown filter value."); }
    }
    private static NexusException fail(HttpStatus status, String code, String message) { return new NexusException(status, code, message); }
}