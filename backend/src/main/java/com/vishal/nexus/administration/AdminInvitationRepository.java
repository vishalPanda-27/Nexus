package com.vishal.nexus.administration;

import com.vishal.nexus.auth.ManagerInvitation;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AdminInvitationRepository extends JpaRepository<ManagerInvitation, String>, JpaSpecificationExecutor<ManagerInvitation> {
    // Shared row lock with AuthService.lockByHash: revocation and redemption cannot both win.
    @Query(value = "select * from manager_invitations where id = :id for update", nativeQuery = true)
    Optional<ManagerInvitation> lockById(@Param("id") String id);
}