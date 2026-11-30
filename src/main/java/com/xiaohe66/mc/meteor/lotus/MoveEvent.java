package com.xiaohe66.mc.meteor.lotus;

public class MoveEvent extends Event {
   private double a;
   private double b;
   private double c;

   public MoveEvent(double decimalValue, double decimalValue2, double decimalValue3) {
      super(EventPhase.a);
      this.a = decimalValue;
      this.b = decimalValue2;
      this.c = decimalValue3;
   }

   public double a() {
      return this.a;
   }

   public void a(double decimalValue) {
      this.a = decimalValue;
   }

   public double b() {
      return this.b;
   }

   public void b(double decimalValue) {
      this.b = decimalValue;
   }

   public double c() {
      return this.c;
   }

   public void c(double decimalValue) {
      this.c = decimalValue;
   }
}
