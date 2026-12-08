package com.vishal.nexus.meeting;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MeetingHistoryRepository extends JpaRepository<MeetingHistory,String> {
 List<MeetingHistory> findByMeetingIdOrderByCreatedAtAsc(String meetingId);
}
