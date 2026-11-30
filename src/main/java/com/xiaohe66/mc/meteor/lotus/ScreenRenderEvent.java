package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class ScreenRenderEvent extends Event {
   private static final ScreenRenderEvent a = new ScreenRenderEvent();
   private DrawContext drawContext;
   private TextRenderer textRenderer;
   private int d;
   private int e;

   public ScreenRenderEvent() {
      super(EventPhase.b);
   }

   public static ScreenRenderEvent a(DrawContext drawContext2, TextRenderer textRenderer2, int number, int number2) {
      a.drawContext = drawContext2;
      a.textRenderer = textRenderer2;
      a.d = number;
      a.e = number2;
      return a;
   }

   public DrawContext a() {
      return this.drawContext;
   }

   public TextRenderer b() {
      return this.textRenderer;
   }

   public int c() {
      return this.d;
   }

   public int d() {
      return this.e;
   }
}
