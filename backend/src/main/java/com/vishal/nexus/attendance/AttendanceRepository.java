package com.vishal.nexus.attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<AttendanceSession, String> {
    Optional<AttendanceSession> findByUserIdAndCheckOutIsNull(String userId);
    Optional<AttendanceSession> findByUserIdAndWorkDate(String userId, LocalDate date);
    Page<AttendanceSession> findByUserIdAndWorkDateBetween(String userId, LocalDate from, LocalDate to, Pageable page);
    Page<AttendanceSession> findByWorkDateBetween(LocalDate from, LocalDate to, Pageable page);
    List<AttendanceSession> findByUserIdAndWorkDateBetween(String userId, LocalDate from, LocalDate to);
}