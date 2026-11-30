package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

public class MouseScrollEvent extends Cancellable {
   private static final MouseScrollEvent INSTANCE = new MouseScrollEvent();
   private double b;
   private double c;
   private double d;
   private int e;
   private int f;

   public static MouseScrollEvent a(double decimalValue, double decimalValue2, double decimalValue3, int number, int number2) {
      INSTANCE.c = decimalValue;
      INSTANCE.d = decimalValue2;
      INSTANCE.b = decimalValue3;
      INSTANCE.e = number;
      INSTANCE.f = number2;
      INSTANCE.setCancelled(false);
      return INSTANCE;
   }

   public double a() {
      return this.b;
   }

   public double b() {
      return this.c;
   }

   public double c() {
      return this.d;
   }

   public int d() {
      return this.e;
   }

   public int e() {
      return this.f;
   }
}
