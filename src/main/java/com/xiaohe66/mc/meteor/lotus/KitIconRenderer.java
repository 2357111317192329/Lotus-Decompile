package com.xiaohe66.mc.meteor.lotus;

import java.awt.Color;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.joml.Matrix3x2fStack;

public class KitIconRenderer {
   private final Setting<Double> a;
   private final Setting<Integer> b;
   private final Setting<Integer> c;

   public KitIconRenderer(Setting<Double> setting, Setting<Integer> setting2, Setting<Integer> setting3) {
      this.a = setting;
      this.b = setting2;
      this.c = setting3;
   }

   public void a(DrawContext drawContext) {
      int number = MeteorClient.mc.getWindow().getScaledWidth();
      int number2 = MeteorClient.mc.getWindow().getScaledHeight();
      short shortValue = 182;
      byte byteValue = 22;
      int number3 = (number - shortValue) / 2 + 3;
      int number4 = number2 - byteValue + 3;

      for (int slotIndex = 0; slotIndex < 9; slotIndex++) {
         ItemStack stack = MeteorClient.mc.player.getInventory().getStack(slotIndex);
         if (stack != null && HeItemUtils.a(stack.getItem())) {
            int number5 = number3 + slotIndex * 20;
            this.a(drawContext, stack, number5, number4);
         }
      }
   }

   public void a(DrawContext drawContext, List<Slot> slotList) {
      for (Slot slot : slotList) {
         ItemStack stack = slot.getStack();
         if (stack != null && HeItemUtils.a(stack.getItem())) {
            this.a(drawContext, stack, slot.x, slot.y);
         }
      }
   }

   private void a(DrawContext drawContext, ItemStack stack, int number, int number2) {
      ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);
      ItemStack stack2 = shulkerBoxReader.g();
      if (!stack2.isEmpty()) {
         float floatValue = ((Double)this.a.get()).floatValue();
         Matrix3x2fStack matrix3x2fStack = drawContext.getMatrices();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(number + (Integer)this.b.get(), number2 + (Integer)this.c.get());
         matrix3x2fStack.scale(floatValue, floatValue);
         drawContext.drawItem(stack2, 0, 0);
         matrix3x2fStack.popMatrix();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(-2.0F, 0.0F);
         byte byteValue = 2;
         byte byteValue2 = 12;
         int maxCount = (int)(stack2.getCount() * 1.0 / stack2.getMaxCount() / 27.0 * byteValue2);
         int number3 = number + 16;
         int number4 = number + 17;
         int number5 = number2 + byteValue;
         int number6 = number5 + byteValue2;
         if (maxCount == byteValue2) {
            drawContext.fill(number3, number5, number4, number6, new Color(255, 0, 0).getRGB());
         } else {
            int number7 = number6 - maxCount;
            drawContext.fill(number3, number5, number4, number7, -1);
            drawContext.fill(number3, number7, number4, number6, -16711936);
         }

         matrix3x2fStack.popMatrix();
      }
   }
}
