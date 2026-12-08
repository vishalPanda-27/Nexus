package com.vishal.nexus.work;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WorkPolicyTest {
 @Test void nextStageStaysLockedUntilEveryTaskIsApproved(){
  assertEquals(List.of("ACTIVE","LOCKED"),WorkPolicy.cascade(List.of("ACTIVE","LOCKED"),List.of(List.of("COMPLETED","SUBMITTED"),List.of("TODO"))));
  assertEquals(List.of("COMPLETED","ACTIVE"),WorkPolicy.cascade(List.of("ACTIVE","LOCKED"),List.of(List.of("COMPLETED","COMPLETED"),List.of("TODO"))));}
 @Test void emptyStageNeverCompletesOnItsOwn(){assertEquals(List.of("ACTIVE","LOCKED"),WorkPolicy.cascade(List.of("ACTIVE","LOCKED"),List.of(List.of(),List.of())));}
 @Test void lockedStageTasksCannotBeStartedOrSubmitted(){assertFalse(WorkPolicy.canStart("LOCKED","TODO"));assertFalse(WorkPolicy.canSubmit("LOCKED","TODO"));assertTrue(WorkPolicy.canSubmit("ACTIVE","REVISION"));}
 @Test void onlySubmittedWorkIsReviewable(){assertTrue(WorkPolicy.canReview("ACTIVE","SUBMITTED"));assertFalse(WorkPolicy.canReview("ACTIVE","IN_PROGRESS"));}
 @Test void approvalCompletesAndRevisionReopens(){assertEquals("COMPLETED",WorkPolicy.afterReview("APPROVED"));assertEquals("REVISION",WorkPolicy.afterReview("REVISION"));}
}
