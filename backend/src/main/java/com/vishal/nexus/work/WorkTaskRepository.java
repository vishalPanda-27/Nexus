package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkTaskRepository extends JpaRepository<WorkTask,String> {
 List<WorkTask> findByProjectIdOrderByCreatedAtAsc(String projectId);
 List<WorkTask> findByProjectIdIn(Collection<String> projectIds);
 List<WorkTask> findByStageId(String stageId);
 @Query("select t from WorkTask t where exists(select a.id from WorkAssignee a where a.id.taskId=t.id and a.id.userId=:u) order by t.updatedAt desc")
 List<WorkTask> assignedTo(@Param("u") String user);
}
