package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.screen.slot.Slot;

public class IsPointOverSlotEvent extends Event {
   private static final IsPointOverSlotEvent a = new IsPointOverSlotEvent();
   private Slot slot;
   private double c;
   private double d;
   private boolean e;

   public IsPointOverSlotEvent() {
      super(EventPhase.a);
   }

   public static IsPointOverSlotEvent a(Slot slot2, double decimalValue, double decimalValue2) {
      a.a(false);
      a.slot = slot2;
      a.c = decimalValue;
      a.d = decimalValue2;
      a.e = false;
      return a;
   }

   public Slot a() {
      return this.slot;
   }

   public double b() {
      return this.c;
   }

   public double c() {
      return this.d;
   }

   public boolean d() {
      return this.e;
   }

   public void b(boolean condition) {
      this.e = condition;
   }
}
