package com.vishal.nexus.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ManagerInvitationRepository extends JpaRepository<ManagerInvitation, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ManagerInvitation t where t.tokenHash = :hash")
    Optional<ManagerInvitation> lockByHash(@Param("hash") String hash);
}
