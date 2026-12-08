package com.vishal.nexus.notification;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
public final class NotificationDtos {
 private NotificationDtos(){}
 public record Item(String id,String category,String kind,boolean critical,String title,String body,String link,boolean read,Instant createdAt){
  static Item of(Notification n){return new Item(n.getId(),n.getCategory(),n.getKind(),n.isCritical(),n.getTitle(),n.getBody(),n.getLink(),n.getReadAt()!=null,n.getCreatedAt());}}
 public record Page(List<Item> items,int page,int size,long totalElements,long unread){}
 public record UnreadCount(long unread){}
 public record Preferences(@NotNull Boolean meetings,@NotNull Boolean attendance,@NotNull Boolean reminders,@NotNull Boolean system,Boolean work){}
 public record Announcement(@NotBlank @Size(max=160) String title,@NotBlank @Size(max=1000) String body,boolean critical){}
 public record Sent(int recipients){}
}
