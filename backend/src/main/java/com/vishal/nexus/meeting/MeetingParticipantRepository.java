package com.vishal.nexus.meeting;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipant,String> {
 List<MeetingParticipant> findByMeetingId(String meetingId);
 List<MeetingParticipant> findByMeetingIdIn(Collection<String> meetingIds);
 Optional<MeetingParticipant> findByMeetingIdAndUserId(String meetingId,String userId);
}
