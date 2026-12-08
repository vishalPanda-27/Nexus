package com.vishal.nexus.availability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface CorrectionRepository extends JpaRepository<AttendanceCorrection,String> {
 boolean existsBySessionIdAndStatus(String sessionId,String status);
 Page<AttendanceCorrection> findByUserId(String owner,Pageable page);
 Page<AttendanceCorrection> findByStatus(String status,Pageable page);
 @Query("select c.userId from AttendanceCorrection c where c.id = :id")
 Optional<String> ownerOf(@Param("id") String id);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select c from AttendanceCorrection c where c.id = :id")
 Optional<AttendanceCorrection> lockCorrection(@Param("id") String id);
}
