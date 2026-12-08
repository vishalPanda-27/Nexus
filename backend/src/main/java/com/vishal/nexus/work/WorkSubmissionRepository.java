package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkSubmissionRepository extends JpaRepository<WorkSubmission,String> {
 List<WorkSubmission> findByTaskIdInOrderBySubmittedAtAsc(Collection<String> taskIds);
}
