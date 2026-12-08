package com.vishal.nexus.work;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WorkReviewRepository extends JpaRepository<WorkReview,String> {
 List<WorkReview> findByTaskIdInOrderByReviewedAtAsc(Collection<String> taskIds);
}
