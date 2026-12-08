package com.vishal.nexus.administration;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAudit, String> {
    long countByInvitationIdAndAction(String invitationId, String action);
}