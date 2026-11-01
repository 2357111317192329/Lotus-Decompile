package com.xiaohe66.mc.meteor.lotus.event;

public class ElytraTakeoffEvent extends Event {
   private final ElytraTakeoffEvent.TakeoffResult result;
   private final String reason;

   public ElytraTakeoffEvent(ElytraTakeoffEvent.TakeoffResult result) {
      this(result, null);
   }

   public ElytraTakeoffEvent(ElytraTakeoffEvent.TakeoffResult result, String reason) {
      super(Event.Stage.Post);
      this.result = result;
      this.reason = reason;
   }

   public ElytraTakeoffEvent.TakeoffResult getResult() {
      return this.result;
   }

   public String getReason() {
      return this.reason;
   }

   public boolean isSuccess() {
      return this.result == ElytraTakeoffEvent.TakeoffResult.SUCCESS;
   }

   public boolean isFailed() {
      return this.result == ElytraTakeoffEvent.TakeoffResult.FAILED;
   }

   public enum TakeoffResult {
      SUCCESS,
      FAILED;

      TakeoffResult() {
      }
   }
}
