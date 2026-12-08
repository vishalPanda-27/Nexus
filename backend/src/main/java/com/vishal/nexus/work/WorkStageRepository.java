package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkStageRepository extends JpaRepository<WorkStage,String> {
 List<WorkStage> findByProjectIdOrderByPositionAsc(String projectId);
 List<WorkStage> findByProjectIdInOrderByPositionAsc(Collection<String> projectIds);
}
