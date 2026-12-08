package com.vishal.nexus.meeting;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface MeetingRepository extends JpaRepository<Meeting,String> {
 String VISIBLE="(m.organizerId=:u or exists(select p.id from MeetingParticipant p where p.meetingId=m.id and p.userId=:u))";
 @Query("select m from Meeting m where m.startsAt<:to and m.endsAt>:from and "+VISIBLE+" order by m.startsAt")
 List<Meeting> visibleBetween(@Param("u") String user,@Param("from") Instant from,@Param("to") Instant to);
 @Query(value="select m from Meeting m where m.endsAt<=:now and "+VISIBLE+" order by m.startsAt desc",
  countQuery="select count(m) from Meeting m where m.endsAt<=:now and "+VISIBLE)
 Page<Meeting> visiblePast(@Param("u") String user,@Param("now") Instant now,Pageable page);
 @Query("select m from Meeting m where m.status='SCHEDULED' and m.id<>:exclude and m.startsAt<:end and m.endsAt>:start and "
  +"(m.organizerId in :users or exists(select p.id from MeetingParticipant p where p.meetingId=m.id and p.userId in :users and p.response<>'DECLINED'))")
 List<Meeting> overlapping(@Param("users") Collection<String> users,@Param("start") Instant start,@Param("end") Instant end,@Param("exclude") String exclude);
 /** Native locking read: avoids loading eager user roles, which would fix the InnoDB snapshot before all locks are held. */
 @Query(value="select id from users where id in (:ids) order by id for update",nativeQuery=true)
 List<String> lockUsers(@Param("ids") Collection<String> ids);
 @Query("select m from Meeting m where m.status='SCHEDULED' and m.startsAt>:from and m.startsAt<=:to order by m.startsAt")
 List<Meeting> startingBetween(@Param("from") Instant from,@Param("to") Instant to);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select m from Meeting m where m.id=:id")
 Optional<Meeting> lockById(@Param("id") String id);
}
