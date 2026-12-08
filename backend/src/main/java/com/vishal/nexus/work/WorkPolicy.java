package com.vishal.nexus.work;
import java.util.*;
/** Pure stage-gating and task-transition rules, kept free of persistence so they are unit-testable. */
public final class WorkPolicy {
 private WorkPolicy(){}
 public static final Set<String> SUBMITTABLE=Set.of("TODO","IN_PROGRESS","REVISION");
 /** A stage is done only when it has at least one task and every task is approved. */
 public static boolean stageDone(Collection<String> taskStatuses){return !taskStatuses.isEmpty()&&taskStatuses.stream().allMatch("COMPLETED"::equals);}
 public static boolean canStart(String stageStatus,String taskStatus){return "ACTIVE".equals(stageStatus)&&("TODO".equals(taskStatus)||"REVISION".equals(taskStatus));}
 public static boolean canSubmit(String stageStatus,String taskStatus){return "ACTIVE".equals(stageStatus)&&SUBMITTABLE.contains(taskStatus);}
 public static boolean canReview(String stageStatus,String taskStatus){return "ACTIVE".equals(stageStatus)&&"SUBMITTED".equals(taskStatus);}
 public static String afterReview(String decision){return "APPROVED".equals(decision)?"COMPLETED":"REVISION";}
 /** Recomputes stage states in order: completed stages stay completed, the first unfinished stage becomes ACTIVE, the rest LOCKED. */
 public static List<String> cascade(List<String> current,List<List<String>> tasksPerStage){
  var out=new ArrayList<String>();boolean open=true;
  for(int i=0;i<current.size();i++){
   if(open&&("COMPLETED".equals(current.get(i))||stageDone(tasksPerStage.get(i)))){out.add("COMPLETED");continue;}
   out.add(open?"ACTIVE":"LOCKED");open=false;}
  return out;}
}
