package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

public class MouseReleaseEvent extends Cancellable {
   private static final MouseReleaseEvent f = new MouseReleaseEvent();
   public double a;
   public double b;
   public int c;
   public int d;
   public int e;

   public static MouseReleaseEvent a(double decimalValue, double decimalValue2, int number, int number2, int number3) {
      f.a = decimalValue;
      f.b = decimalValue2;
      f.c = number;
      f.d = number2;
      f.e = number3;
      f.setCancelled(false);
      return f;
   }
}
