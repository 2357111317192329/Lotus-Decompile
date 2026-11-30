package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.gui.DrawContext;

public class DrawMouseoverTooltipEvent extends Event {
   private static final DrawMouseoverTooltipEvent a = new DrawMouseoverTooltipEvent();
   private DrawContext drawContext;
   private int c;
   private int d;

   public DrawMouseoverTooltipEvent() {
      super(EventPhase.a);
   }

   public static DrawMouseoverTooltipEvent a(DrawContext drawContext2, int number, int number2) {
      a.a(false);
      a.drawContext = drawContext2;
      a.c = number;
      a.d = number2;
      return a;
   }

   public DrawContext a() {
      return this.drawContext;
   }

   public int b() {
      return this.c;
   }

   public int c() {
      return this.d;
   }
}
