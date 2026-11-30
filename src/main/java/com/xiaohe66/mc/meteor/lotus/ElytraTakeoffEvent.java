package com.xiaohe66.mc.meteor.lotus;

public class ElytraTakeoffEvent extends Event {
   private final ElytraTakeoffResult elytraTakeoffResult;
   private final String b;

   public ElytraTakeoffEvent(ElytraTakeoffResult elytraTakeoffResult2) {
      this(elytraTakeoffResult2, null);
   }

   public ElytraTakeoffEvent(ElytraTakeoffResult elytraTakeoffResult, String text) {
      super(EventPhase.b);
      this.elytraTakeoffResult = elytraTakeoffResult;
      this.b = text;
   }

   public ElytraTakeoffResult a() {
      return this.elytraTakeoffResult;
   }

   public String b() {
      return this.b;
   }

   public boolean c() {
      return this.elytraTakeoffResult == ElytraTakeoffResult.a;
   }

   public boolean d() {
      return this.elytraTakeoffResult == ElytraTakeoffResult.b;
   }
}
