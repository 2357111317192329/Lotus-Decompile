package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.screen.slot.Slot;

public class HandledScreenRenderEvent extends Event {
   private static final HandledScreenRenderEvent INSTANCE = new HandledScreenRenderEvent();
   private DrawContext drawContext;
   private TextRenderer textRenderer;
   private int d;
   private int e;
   private Slot slot;

   public HandledScreenRenderEvent() {
      super(EventPhase.b);
   }

   public static HandledScreenRenderEvent a(DrawContext drawContext2, TextRenderer textRenderer2, int number, int number2, Slot slot2) {
      INSTANCE.drawContext = drawContext2;
      INSTANCE.textRenderer = textRenderer2;
      INSTANCE.d = number;
      INSTANCE.e = number2;
      INSTANCE.slot = slot2;
      return INSTANCE;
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

   public Slot k() {
      return this.slot;
   }
}
