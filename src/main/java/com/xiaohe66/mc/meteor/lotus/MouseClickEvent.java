package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

public class MouseClickEvent extends Cancellable {
   private static final MouseClickEvent INSTANCE = new MouseClickEvent();
   public double mouseX;
   public double mouseY;
   public int button;
   public boolean d;
   public int e;
   public int f;

   public static MouseClickEvent a(double decimalValue, double decimalValue2, int number, boolean condition, int number2, int number3) {
      INSTANCE.mouseX = decimalValue;
      INSTANCE.mouseY = decimalValue2;
      INSTANCE.button = number;
      INSTANCE.d = condition;
      INSTANCE.e = number2;
      INSTANCE.f = number3;
      INSTANCE.setCancelled(false);
      return INSTANCE;
   }
}
