package com.vishal.nexus.notification;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
/** In-memory SSE registry (single instance). Clients fall back to polling when a stream is unavailable. */
@Component
public class NotificationStreams {
 private static final int MAX_PER_USER=5;
 private final Map<String,List<SseEmitter>> byUser=new ConcurrentHashMap<>();
 public SseEmitter open(String user){
  var e=new SseEmitter(Duration_MS);var list=byUser.computeIfAbsent(user,k->new CopyOnWriteArrayList<>());
  while(list.size()>=MAX_PER_USER){var old=list.remove(0);old.complete();}
  list.add(e);Runnable drop=()->list.remove(e);e.onCompletion(drop);e.onTimeout(drop);e.onError(x->drop.run());
  send(e,"ready",Map.of("connected",true));return e;}
 private static final long Duration_MS=TimeUnit.MINUTES.toMillis(30);
 public void publish(String user,Object payload){byUser.getOrDefault(user,List.of()).forEach(e->send(e,"notification",payload));}
 private void send(SseEmitter e,String name,Object data){try{e.send(SseEmitter.event().name(name).data(data));}catch(IOException|IllegalStateException x){e.completeWithError(x);}}
 @Scheduled(fixedDelay=25_000) public void heartbeat(){byUser.values().forEach(l->l.forEach(e->{try{e.send(SseEmitter.event().comment("ping"));}catch(IOException|IllegalStateException x){e.completeWithError(x);}}));}
}
