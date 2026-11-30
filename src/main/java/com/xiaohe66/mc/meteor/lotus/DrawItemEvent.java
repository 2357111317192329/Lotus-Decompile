package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class DrawItemEvent extends Event {
   private static final DrawItemEvent INSTANCE = new DrawItemEvent();
   private DrawContext drawContext;
   private ItemStack stack;
   private int x;
   private int y;

   public static DrawItemEvent a(DrawContext drawContext2, ItemStack stack2, int number, int number2) {
      INSTANCE.drawContext = drawContext2;
      INSTANCE.stack = stack2;
      INSTANCE.x = number;
      INSTANCE.y = number2;
      return INSTANCE;
   }

   public DrawItemEvent() {
      super(EventPhase.b);
   }

   public DrawContext a() {
      return this.drawContext;
   }

   public ItemStack b() {
      return this.stack;
   }

   public int c() {
      return this.x;
   }

   public int d() {
      return this.y;
   }
}
