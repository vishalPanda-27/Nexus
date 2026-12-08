package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkAssigneeRepository extends JpaRepository<WorkAssignee,WorkAssignee.Key> {
 @Query("select a from WorkAssignee a where a.id.taskId in :ids") List<WorkAssignee> forTasks(@Param("ids") Collection<String> taskIds);
 @Query("select count(a)>0 from WorkAssignee a where a.id.taskId=:t and a.id.userId=:u") boolean assigned(@Param("t") String task,@Param("u") String user);
 @Modifying @Query("delete from WorkAssignee a where a.id.taskId=:t") void clear(@Param("t") String task);
}
