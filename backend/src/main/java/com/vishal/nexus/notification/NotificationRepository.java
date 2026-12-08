package com.vishal.nexus.notification;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface NotificationRepository extends JpaRepository<Notification,String> {
 @Query("select n from Notification n where n.recipientId=:r and (:category is null or n.category=:category) and (:unread=false or n.readAt is null) order by n.createdAt desc, n.id desc")
 Page<Notification> search(@Param("r") String recipient,@Param("category") String category,@Param("unread") boolean unread,Pageable page);
 long countByRecipientIdAndReadAtIsNull(String recipient);
 Optional<Notification> findByIdAndRecipientId(String id,String recipient);
 boolean existsByDedupeKey(String key);
 @Modifying @Query("update Notification n set n.readAt=:t where n.recipientId=:r and n.readAt is null")
 int markAllRead(@Param("r") String recipient,@Param("t") Instant at);
}
