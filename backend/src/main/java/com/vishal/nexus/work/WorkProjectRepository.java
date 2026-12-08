package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkProjectRepository extends JpaRepository<WorkProject,String> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from WorkProject p where p.id=:id") Optional<WorkProject> lockById(@Param("id") String id);
 // The first database read must be a locking read: a prior task SELECT creates a stale InnoDB snapshot.
 @Query(value="select p.* from work_projects p join work_tasks t on t.project_id=p.id where t.id=:taskId for update",nativeQuery=true)
 Optional<WorkProject> lockByTaskId(@Param("taskId") String taskId);
 @Query("select p from WorkProject p where p.managerId=:u or exists(select a.id from WorkAssignee a, WorkTask t where a.id.taskId=t.id and t.projectId=p.id and a.id.userId=:u) order by p.updatedAt desc")
 List<WorkProject> visible(@Param("u") String user);
 List<WorkProject> findAllByOrderByUpdatedAtDesc();
}
