package com.vishal.nexus.attendance;

import com.vishal.nexus.user.User;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttendanceOwnerRepository extends JpaRepository<User, String> {
    // Lock the existing owner row even when no attendance session exists yet.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockOwner(@Param("id") String id);
}