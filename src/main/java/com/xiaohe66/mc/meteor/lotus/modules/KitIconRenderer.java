package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.awt.Color;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import org.joml.Matrix3x2fStack;


public class KitIconRenderer {
   private final Setting<Double> iconScale;
   private final Setting<Integer> offsetX;
   private final Setting<Integer> offsetY;

   public KitIconRenderer(Setting<Double> iconScale, Setting<Integer> offsetX, Setting<Integer> offsetY) {
      this.iconScale = iconScale;
      this.offsetX = offsetX;
      this.offsetY = offsetY;
   }

   public void render(DrawContext drawContext) {
      int var2 = MeteorClient.mc.getWindow().getScaledWidth();
      int var3 = MeteorClient.mc.getWindow().getScaledHeight();
      short var4 = 182;
      byte var5 = 22;
      int var6 = (var2 - var4) / 2 + 3;
      int var7 = var3 - var5 + 3;

      for (int var8 = 0; var8 < 9; var8++) {
         ItemStack var9 = MeteorClient.mc.player.getInventory().getStack(var8);
         if (var9 != null && HeItemUtils.isShulkerBox(var9.getItem())) {
            int var10 = var6 + var8 * 20;
            int var11 = var7;
            this.drawIcon(drawContext, var9, var10, var11);
         }
      }
   }

   public void every(DrawContext var1, List<Slot> var2) {
      for (Slot var4 : var2) {
         ItemStack var5 = var4.getStack();
         if (var5 != null && HeItemUtils.isShulkerBox(var5.getItem())) {
            this.drawIcon(var1, var5, var4.x, var4.y);
         }
      }
   }

   private void drawIcon(DrawContext drawContext, ItemStack stack, int x, int y) {
      ShulkerBoxReader var5 = new ShulkerBoxReader(stack);
      ItemStack var6 = var5.getMaximumItem();
      if (!var6.isEmpty()) {
         float var7 = this.iconScale.get().floatValue();
         Matrix3x2fStack var8 = drawContext.getMatrices();
         var8.pushMatrix();
         var8.translate(x + this.offsetX.get(), y + this.offsetY.get());
         var8.scale(var7, var7);
         drawContext.drawItem(var6, 0, 0);
         var8.popMatrix();
         var8.pushMatrix();
         var8.translate(-2.0F, 0.0F);
         byte var9 = 2;
         byte var10 = 12;
         int var11 = (int)(var6.getCount() * 1.0 / var6.getMaxCount() / 27.0 * var10);
         int var12 = x + 16;
         int var13 = x + 17;
         int var14 = y + var9;
         int var15 = var14 + var10;
         if (var11 == var10) {
            drawContext.fill(var12, var14, var13, var15, new Color(255, 0, 0).getRGB());
         } else {
            int var16 = var15 - var11;
            drawContext.fill(var12, var14, var13, var16, -1);
            drawContext.fill(var12, var16, var13, var15, -16711936);
         }

         var8.popMatrix();
      }
   }
}
