package com.vishal.nexus.work;
import com.vishal.nexus.attendance.AttendanceSettings;
import com.vishal.nexus.exceptions.*;
import com.vishal.nexus.user.*;
import com.vishal.nexus.notification.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class WorkService {
 private final WorkProjectRepository projects;private final WorkStageRepository stages;private final WorkTaskRepository tasks;
 private final WorkAssigneeRepository assignees;private final WorkSubmissionRepository submissions;private final WorkReviewRepository reviews;
 private final UserRepository users;private final AttendanceSettings settings;private final NotificationService notifications;
 public WorkService(WorkProjectRepository projects,WorkStageRepository stages,WorkTaskRepository tasks,WorkAssigneeRepository assignees,
  WorkSubmissionRepository submissions,WorkReviewRepository reviews,UserRepository users,AttendanceSettings settings,NotificationService notifications){
  this.projects=projects;this.stages=stages;this.tasks=tasks;this.assignees=assignees;this.submissions=submissions;this.reviews=reviews;this.users=users;this.settings=settings;this.notifications=notifications;}
 private Instant now(){return settings.clock().instant();}
 private static NexusException missing(){return new NexusException(HttpStatus.NOT_FOUND,"NOT_FOUND","Project or task not found");}
 private static NexusException state(String m){return new NexusException(HttpStatus.CONFLICT,"WORK_STATE",m);}
 private static NexusException forbidden(String m){return new NexusException(HttpStatus.FORBIDDEN,"FORBIDDEN",m);}
 private static String clean(String s){return s==null?"":s.trim();}
 private boolean manages(WorkProject p,String u,boolean admin){return admin||p.getManagerId().equals(u);}
 private boolean member(WorkProject p,String u){return tasks.findByProjectIdOrderByCreatedAtAsc(p.getId()).stream().anyMatch(t->assignees.assigned(t.getId(),u));}
 private WorkProject readable(String id,String u,boolean admin){var p=projects.findById(id).orElseThrow(WorkService::missing);if(!manages(p,u,admin)&&!member(p,u))throw missing();return p;}
 /** Locks the project row so every stage/task write for a project serializes, keeping stage gating consistent. */
 private WorkProject managed(String id,String u,boolean admin){var p=projects.lockById(id).orElseThrow(WorkService::missing);
  return requireManager(p,u,admin);}
 private WorkProject managedTask(String taskId,String u,boolean admin){
  return requireManager(projects.lockByTaskId(taskId).orElseThrow(WorkService::missing),u,admin);}
 private WorkProject requireManager(WorkProject p,String u,boolean admin){
  if(!manages(p,u,admin)){if(member(p,u))throw forbidden("Only the project manager or an administrator can change this project.");throw missing();}return p;}
 private Map<String,User> people(Collection<String> ids){return users.findAllById(new HashSet<>(ids)).stream().collect(Collectors.toMap(User::getId,Function.identity()));}
 private List<String> activeUsers(List<String> ids){var set=new LinkedHashSet<>(ids);var found=people(set);
  for(var id:set){var x=found.get(id);if(x==null||!x.isEnabled()||!x.isVerified())throw new BadRequestException("One or more assignees are not active accounts.");}return List.copyOf(set);}

 // ---------- reads ----------
 @Transactional(readOnly=true)
 public List<WorkDtos.ProjectSummary> list(String u,boolean admin){return summaries(admin?projects.findAllByOrderByUpdatedAtDesc():projects.visible(u),u,admin);}
 private List<WorkDtos.ProjectSummary> summaries(List<WorkProject> list,String u,boolean admin){
  if(list.isEmpty())return List.of();var ids=list.stream().map(WorkProject::getId).toList();
  var st=stages.findByProjectIdInOrderByPositionAsc(ids).stream().collect(Collectors.groupingBy(WorkStage::getProjectId));
  var tk=tasks.findByProjectIdIn(ids).stream().collect(Collectors.groupingBy(WorkTask::getProjectId));
  var names=people(list.stream().map(WorkProject::getManagerId).toList());
  return list.stream().map(p->summary(p,st.getOrDefault(p.getId(),List.of()),tk.getOrDefault(p.getId(),List.of()),names,u,admin)).toList();}
 private WorkDtos.ProjectSummary summary(WorkProject p,List<WorkStage> st,List<WorkTask> tk,Map<String,User> names,String u,boolean admin){
  var cur=st.stream().filter(s->"ACTIVE".equals(s.getStatus())).map(WorkStage::getName).findFirst().orElse(null);
  return new WorkDtos.ProjectSummary(p.getId(),p.getTitle(),p.getDescription(),p.getStatus(),person(p.getManagerId(),names),st.size(),
   (int)st.stream().filter(s->"COMPLETED".equals(s.getStatus())).count(),cur,tk.size(),(int)tk.stream().filter(t->"COMPLETED".equals(t.getStatus())).count(),manages(p,u,admin),p.getUpdatedAt());}
 private static WorkDtos.Person person(String id,Map<String,User> names){var x=names.get(id);return new WorkDtos.Person(id,x==null?"Unknown":x.getDisplayName());}
 @Transactional(readOnly=true)
 public WorkDtos.ProjectDetail detail(String u,boolean admin,String id){var p=readable(id,u,admin);return build(p,u,admin);}
 private WorkDtos.ProjectDetail build(WorkProject p,String u,boolean admin){
  var st=stages.findByProjectIdOrderByPositionAsc(p.getId());var tk=tasks.findByProjectIdOrderByCreatedAtAsc(p.getId());
  var views=taskViews(tk,st,p,u,admin);var names=people(List.of(p.getManagerId()));
  var byStage=views.stream().collect(Collectors.groupingBy(WorkDtos.Task::stageId,LinkedHashMap::new,Collectors.toList()));
  var out=st.stream().map(s->{var ts=byStage.getOrDefault(s.getId(),List.of());
   var rated=ts.stream().filter(t->"COMPLETED".equals(t.status())&&t.latestReview()!=null).mapToInt(t->t.latestReview().rating()).average();
   return new WorkDtos.Stage(s.getId(),s.getPosition(),s.getName(),s.getDescription(),s.getStatus(),ts.size(),
    (int)ts.stream().filter(t->"COMPLETED".equals(t.status())).count(),rated.isPresent()?Math.round(rated.getAsDouble()*10)/10.0:null,ts);}).toList();
  return new WorkDtos.ProjectDetail(summary(p,st,tk,names,u,admin),out);}
 private List<WorkDtos.Task> taskViews(List<WorkTask> tk,List<WorkStage> st,WorkProject p,String u,boolean admin){
  if(tk.isEmpty())return List.of();var ids=tk.stream().map(WorkTask::getId).toList();
  var as=assignees.forTasks(ids).stream().collect(Collectors.groupingBy(a->a.getId().getTaskId()));
  var subs=submissions.findByTaskIdInOrderBySubmittedAtAsc(ids).stream().collect(Collectors.groupingBy(WorkSubmission::getTaskId));
  var revs=reviews.findByTaskIdInOrderByReviewedAtAsc(ids).stream().collect(Collectors.groupingBy(WorkReview::getTaskId));
  var who=new HashSet<String>();as.values().forEach(l->l.forEach(a->who.add(a.getId().getUserId())));
  subs.values().forEach(l->l.forEach(s->who.add(s.getSubmitterId())));revs.values().forEach(l->l.forEach(r->who.add(r.getReviewerId())));
  var names=people(who);var stageStatus=st.stream().collect(Collectors.toMap(WorkStage::getId,WorkStage::getStatus));boolean mgr=manages(p,u,admin);
  return tk.stream().map(t->{var a=as.getOrDefault(t.getId(),List.of()).stream().map(x->person(x.getId().getUserId(),names)).toList();
   var s=subs.getOrDefault(t.getId(),List.of());var r=revs.getOrDefault(t.getId(),List.of()).stream().map(x->new WorkDtos.Review(person(x.getReviewerId(),names),x.getRating(),x.getDecision(),x.getFeedback(),x.getReviewedAt())).toList();
   var ls=s.isEmpty()?null:s.get(s.size()-1);boolean mine=a.stream().anyMatch(x->x.id().equals(u));var ss=stageStatus.get(t.getStageId());
   return new WorkDtos.Task(t.getId(),t.getStageId(),t.getTitle(),t.getDescription(),t.getDueDate(),t.getStatus(),a,
    ls==null?null:new WorkDtos.Submission(ls.getId(),person(ls.getSubmitterId(),names),ls.getNotes(),ls.getLink(),ls.getSubmittedAt()),
    r.isEmpty()?null:r.get(r.size()-1),r,mine&&WorkPolicy.canSubmit(ss,t.getStatus()),
    mgr&&WorkPolicy.canReview(ss,t.getStatus())&&(ls==null||!ls.getSubmitterId().equals(u)),t.getUpdatedAt());}).toList();}
 @Transactional(readOnly=true)
 public List<WorkDtos.MyTask> myTasks(String u){
  var mine=tasks.assignedTo(u);if(mine.isEmpty())return List.of();var out=new ArrayList<WorkDtos.MyTask>();
  var byProject=mine.stream().collect(Collectors.groupingBy(WorkTask::getProjectId,LinkedHashMap::new,Collectors.toList()));
  for(var e:byProject.entrySet()){var p=projects.findById(e.getKey()).orElseThrow();var st=stages.findByProjectIdOrderByPositionAsc(p.getId());
   var sm=st.stream().collect(Collectors.toMap(WorkStage::getId,Function.identity()));
   for(var v:taskViews(e.getValue(),st,p,u,false)){var s=sm.get(v.stageId());out.add(new WorkDtos.MyTask(p.getId(),p.getTitle(),s.getName(),s.getStatus(),v));}}
  return out;}

 /** Managers see all tasks in projects they own; other members see only their assignments. Admins see all. */
 @Transactional(readOnly=true)
 public List<WorkDtos.BoardTask> board(String u,boolean admin){
  var visible=admin?projects.findAllByOrderByUpdatedAtDesc():projects.visible(u);
  var out=new ArrayList<WorkDtos.BoardTask>();
  for(var p:visible){boolean manage=manages(p,u,admin);var st=stages.findByProjectIdOrderByPositionAsc(p.getId());
   var tk=tasks.findByProjectIdOrderByCreatedAtAsc(p.getId()).stream().filter(t->manage||assignees.assigned(t.getId(),u)).toList();
   var sm=st.stream().collect(Collectors.toMap(WorkStage::getId,Function.identity()));
   for(var v:taskViews(tk,st,p,u,admin)){var stage=sm.get(v.stageId());out.add(new WorkDtos.BoardTask(p.getId(),p.getTitle(),stage.getName(),stage.getStatus(),manage,v));}}
  out.sort(Comparator.comparing((WorkDtos.BoardTask t)->t.task().updatedAt()).reversed());return out;}
 private void event(String recipient,String actor,String type,String title,String body,WorkProject p,String key){
  if(!recipient.equals(actor))notifications.notify(recipient,NotificationKind.WORK,type,title,body,"/work/projects/"+p.getId(),"work:"+key+":"+recipient);}
 private Set<String> projectRecipients(WorkProject p){var ids=new LinkedHashSet<String>();ids.add(p.getManagerId());
  for(var t:tasks.findByProjectIdOrderByCreatedAtAsc(p.getId()))for(var a:assignees.forTasks(List.of(t.getId())))ids.add(a.getId().getUserId());return ids;}
 private void assignmentEvents(WorkProject p,WorkTask t,List<String> who,String actor,String key){
  for(var id:who)event(id,actor,"WORK_ASSIGNED","Task assigned",t.getTitle()+" · "+p.getTitle(),p,key);}

 // ---------- manager writes ----------
 @Transactional
 public WorkDtos.ProjectDetail create(String u,WorkDtos.ProjectInput in){
  var p=new WorkProject();p.setId(UUID.randomUUID().toString());p.setManagerId(u);p.setTitle(clean(in.title()));p.setDescription(clean(in.description()));
  p.setStatus("ACTIVE");p.setCreatedAt(now());p.setUpdatedAt(now());projects.saveAndFlush(p);
  int i=0;for(var s:in.stages())stages.save(stage(p.getId(),i++,s,i==1?"ACTIVE":"LOCKED"));stages.flush();return build(p,u,false);}
 private WorkStage stage(String project,int pos,WorkDtos.StageInput in,String status){var s=new WorkStage();s.setId(UUID.randomUUID().toString());s.setProjectId(project);s.setPosition(pos);
  s.setName(clean(in.name()));s.setDescription(clean(in.description()));s.setStatus(status);if("ACTIVE".equals(status))s.setUnlockedAt(now());return s;}
 @Transactional
 public WorkDtos.ProjectDetail addStage(String u,boolean admin,String projectId,WorkDtos.StageInput in){
  var p=managed(projectId,u,admin);var st=stages.findByProjectIdOrderByPositionAsc(projectId);if(st.size()>=20)throw new BadRequestException("A project can have at most 20 stages.");
  boolean allDone=st.stream().allMatch(s->"COMPLETED".equals(s.getStatus()));
  stages.saveAndFlush(stage(projectId,st.size(),in,allDone?"ACTIVE":"LOCKED"));
  if(allDone){p.setStatus("ACTIVE");p.setCompletedAt(null);}touch(p);return build(p,u,admin);}
 @Transactional
 public WorkDtos.ProjectDetail addTask(String u,boolean admin,String projectId,WorkDtos.TaskInput in){
  var p=managed(projectId,u,admin);var s=stages.findById(in.stageId()).filter(x->x.getProjectId().equals(projectId)).orElseThrow(WorkService::missing);
  if("COMPLETED".equals(s.getStatus()))throw state("Completed stages cannot receive new tasks.");
  var who=activeUsers(in.assigneeIds());
  var t=new WorkTask();t.setId(UUID.randomUUID().toString());t.setProjectId(projectId);t.setStageId(s.getId());t.setTitle(clean(in.title()));t.setDescription(clean(in.description()));
  t.setDueDate(in.dueDate());t.setStatus("TODO");t.setCreatedAt(now());t.setUpdatedAt(now());tasks.saveAndFlush(t);
  for(var w:who)assignees.save(assignee(t.getId(),w));assignees.flush();assignmentEvents(p,t,who,u,"assigned:"+t.getId());touch(p);return build(p,u,admin);}
 private WorkAssignee assignee(String task,String user){var a=new WorkAssignee();a.setId(new WorkAssignee.Key(task,user));a.setAssignedAt(now());return a;}
 @Transactional
 public WorkDtos.ProjectDetail assign(String u,boolean admin,String taskId,WorkDtos.AssignInput in){
  var p=managedTask(taskId,u,admin);var t=tasks.findById(taskId).orElseThrow();
  if("COMPLETED".equals(t.getStatus()))throw state("Approved tasks cannot be reassigned.");
  var previous=assignees.forTasks(List.of(taskId)).stream().map(a->a.getId().getUserId()).collect(Collectors.toSet());
  var who=activeUsers(in.assigneeIds());
  for(var old:previous)if(!who.contains(old))assignees.deleteById(new WorkAssignee.Key(taskId,old));
  assignees.flush();for(var w:who)if(!previous.contains(w))assignees.save(assignee(taskId,w));
  t.setUpdatedAt(now());tasks.save(t);assignees.flush();var change=UUID.randomUUID().toString();
  assignmentEvents(p,t,who.stream().filter(id->!previous.contains(id)).toList(),u,"assigned:"+change);
  for(var id:previous)if(!who.contains(id))event(id,u,"WORK_UNASSIGNED","Task assignment removed",t.getTitle()+" · "+p.getTitle(),p,"removed:"+change);
  touch(p);return build(p,u,admin);}
 @Transactional
 public WorkDtos.ProjectDetail review(String u,boolean admin,String taskId,WorkDtos.ReviewInput in){
  var p=managedTask(taskId,u,admin);var t=tasks.findById(taskId).orElseThrow();
  var s=stages.findById(t.getStageId()).orElseThrow();
  if(!WorkPolicy.canReview(s.getStatus(),t.getStatus()))throw state("Only submitted tasks in the active stage can be reviewed.");
  var subs=submissions.findByTaskIdInOrderBySubmittedAtAsc(List.of(taskId));var last=subs.get(subs.size()-1);
  if(last.getSubmitterId().equals(u))throw forbidden("You cannot rate your own submission.");
  if("REVISION".equals(in.decision())&&clean(in.feedback()).isEmpty())throw new BadRequestException("Explain what needs to change when requesting a revision.");
  var r=new WorkReview();r.setId(UUID.randomUUID().toString());r.setTaskId(taskId);r.setSubmissionId(last.getId());r.setReviewerId(u);r.setRating(in.rating());
  r.setDecision(in.decision());r.setFeedback(clean(in.feedback()));r.setReviewedAt(now());reviews.saveAndFlush(r);
  t.setStatus(WorkPolicy.afterReview(in.decision()));t.setUpdatedAt(now());if("COMPLETED".equals(t.getStatus()))t.setCompletedAt(now());tasks.saveAndFlush(t);
  var recipients=new LinkedHashSet<String>();recipients.add(last.getSubmitterId());for(var a:assignees.forTasks(List.of(taskId)))recipients.add(a.getId().getUserId());
  for(var id:recipients)event(id,u,"APPROVED".equals(in.decision())?"WORK_APPROVED":"WORK_REVISION", "APPROVED".equals(in.decision())?"Work approved":"Revision requested",t.getTitle()+" · "+in.rating()+"/5"+(clean(in.feedback()).isEmpty()?"":" · "+clean(in.feedback())),p,"review:"+r.getId());
  cascade(p,u);touch(p);return build(p,u,admin);}
 /** Applies stage gating after an approval: unlocks the next stage only when every task in the current one is approved. */
 private void cascade(WorkProject p,String actor){
  var st=stages.findByProjectIdOrderByPositionAsc(p.getId());var tk=tasks.findByProjectIdOrderByCreatedAtAsc(p.getId());
  var per=st.stream().map(s->tk.stream().filter(t->t.getStageId().equals(s.getId())).map(WorkTask::getStatus).toList()).toList();
  var next=WorkPolicy.cascade(st.stream().map(WorkStage::getStatus).toList(),per);
  for(int i=0;i<st.size();i++){var s=st.get(i);var n=next.get(i);if(n.equals(s.getStatus()))continue;
   if("COMPLETED".equals(n))s.setCompletedAt(now());if("ACTIVE".equals(n)){s.setUnlockedAt(now());for(var id:projectRecipients(p))event(id,actor,"WORK_STAGE_UNLOCKED","Stage unlocked",s.getName()+" · "+p.getTitle(),p,"unlocked:"+s.getId());}s.setStatus(n);stages.save(s);}
  if(next.stream().allMatch("COMPLETED"::equals)){p.setStatus("COMPLETED");p.setCompletedAt(now());for(var id:projectRecipients(p))event(id,actor,"WORK_PROJECT_COMPLETED","Project completed",p.getTitle(),p,"completed:"+UUID.randomUUID());}}
 private void touch(WorkProject p){p.setUpdatedAt(now());projects.saveAndFlush(p);}

 // ---------- assignee writes ----------
 private WorkTask ownTask(String u,String taskId,WorkProject[] holder){
  var p=projects.lockByTaskId(taskId).orElseThrow(WorkService::missing);
  if(!assignees.assigned(taskId,u))throw missing();holder[0]=p;return tasks.findById(taskId).orElseThrow();}
 @Transactional
 public WorkDtos.MyTask start(String u,String taskId){
  var h=new WorkProject[1];var t=ownTask(u,taskId,h);var s=stages.findById(t.getStageId()).orElseThrow();
  if("LOCKED".equals(s.getStatus()))throw state("This stage is locked until the previous stage is complete.");
  if(!WorkPolicy.canStart(s.getStatus(),t.getStatus()))throw state("This task cannot be started now.");
  t.setStatus("IN_PROGRESS");t.setUpdatedAt(now());tasks.saveAndFlush(t);touch(h[0]);return mine(u,taskId);}
 @Transactional
 public WorkDtos.MyTask submit(String u,String taskId,WorkDtos.SubmitInput in){
  var h=new WorkProject[1];var t=ownTask(u,taskId,h);var s=stages.findById(t.getStageId()).orElseThrow();
  if("LOCKED".equals(s.getStatus()))throw state("This stage is locked until the previous stage is complete.");
  if(!WorkPolicy.canSubmit(s.getStatus(),t.getStatus()))throw state("SUBMITTED".equals(t.getStatus())?"This task is already awaiting review.":"This task cannot be submitted now.");
  var sub=new WorkSubmission();sub.setId(UUID.randomUUID().toString());sub.setTaskId(taskId);sub.setSubmitterId(u);sub.setNotes(clean(in.notes()));sub.setLink(clean(in.link()));sub.setSubmittedAt(now());
  submissions.saveAndFlush(sub);t.setStatus("SUBMITTED");t.setUpdatedAt(now());tasks.saveAndFlush(t);event(h[0].getManagerId(),u,"WORK_SUBMITTED","Work awaiting review",t.getTitle()+" · "+h[0].getTitle(),h[0],"submitted:"+sub.getId());touch(h[0]);return mine(u,taskId);}
 private WorkDtos.MyTask mine(String u,String taskId){return myTasks(u).stream().filter(x->x.task().id().equals(taskId)).findFirst().orElseThrow(WorkService::missing);}
}
