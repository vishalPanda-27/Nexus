package com.vishal.nexus.administration;

import com.vishal.nexus.user.User;
import org.springframework.data.jpa.repository.*;

public interface AdminUserRepository extends JpaRepository<User, String>, JpaSpecificationExecutor<User> {}