package com.xiaohe66.mc.meteor.lotus;

public class Event {
   private final EventPhase eventPhase;
   private boolean b = false;

   public Event(EventPhase eventPhase) {
      this.eventPhase = eventPhase;
   }

   public void e() {
      this.a(true);
   }

   public boolean f() {
      return this.b;
   }

   public void a(boolean condition) {
      this.b = condition;
   }

   public boolean g() {
      return this.b;
   }

   public EventPhase h() {
      return this.eventPhase;
   }

   public boolean i() {
      return this.eventPhase == EventPhase.b;
   }

   public boolean j() {
      return this.eventPhase == EventPhase.a;
   }
}
