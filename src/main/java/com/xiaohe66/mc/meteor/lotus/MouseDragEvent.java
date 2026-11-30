package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

public class MouseDragEvent extends Cancellable {
   private static final MouseDragEvent h = new MouseDragEvent();
   public double a;
   public double b;
   public int c;
   public double d;
   public double e;
   public int f;
   public int g;

   public static MouseDragEvent a(double decimalValue, double decimalValue2, int number, double decimalValue3, double decimalValue4, int number2, int number3) {
      h.a = decimalValue;
      h.b = decimalValue2;
      h.c = number;
      h.d = decimalValue3;
      h.e = decimalValue4;
      h.f = number2;
      h.g = number3;
      h.setCancelled(false);
      return h;
   }
}
