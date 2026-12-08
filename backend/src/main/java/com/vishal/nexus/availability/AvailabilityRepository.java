package com.vishal.nexus.availability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;
public interface AvailabilityRepository extends JpaRepository<AvailabilityEntry,String> {
 List<AvailabilityEntry> findByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(String owner,LocalDate from,LocalDate to);
 Optional<AvailabilityEntry> findByIdAndUserId(String id,String owner);
}
