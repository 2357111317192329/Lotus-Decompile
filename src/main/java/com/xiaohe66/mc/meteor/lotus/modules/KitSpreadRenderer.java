package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import com.xiaohe66.mc.meteor.lotus.event.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.event.ScreenRenderEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.joml.Matrix3x2fStack;


public class KitSpreadRenderer {
   private static final int MARGIN = 18;
   private static final int SLOT_SIZE = 2;
   protected final MinecraftClient mc = MinecraftClient.getInstance();
   private final Setting<Integer> top;
   private final Setting<Integer> left;
   private final Setting<Integer> spacing;
   private final Setting<Double> compact;
   private final Setting<Boolean> scale;
   private final Setting<Integer> backgroundAlpha;
   private int scrollOffset = 0;
   private int lastSyncId = 0;

   public KitSpreadRenderer(
      Setting<Integer> top, Setting<Integer> left, Setting<Integer> spacing, Setting<Double> scale, Setting<Boolean> compact, Setting<Integer> backgroundAlpha
   ) {
      this.top = top;
      this.left = left;
      this.spacing = spacing;
      this.compact = scale;
      this.scale = compact;
      this.backgroundAlpha = backgroundAlpha;
   }

   public void onOpenScreen(ScreenRenderEvent event) {
      List<ShulkerBoxReader> var2 = this.collectReaders();
      if (!var2.isEmpty()) {
         if (this.lastSyncId != this.mc.player.currentScreenHandler.syncId) {
            this.scrollOffset = 0;
            this.lastSyncId = this.mc.player.currentScreenHandler.syncId;
         }

         DrawContext var3 = event.getDrawContext();
         var3.createNewRootLayer();
         Matrix3x2fStack var4 = var3.getMatrices();
         var4.pushMatrix();
         float var5 = this.compact.get().floatValue();
         var4.scale(var5, var5);
         float var6 = this.scrollOffset / var5;
         int var7 = this.left.get();
         int var8 = this.top.get() + (int)var6;
         ItemStack var9 = ItemStack.EMPTY;

         for (ShulkerBoxReader var11 : var2) {
            List<ItemStack> var12 = this.scale.get() ? var11.getCondensed() : new ArrayList<>(var11.getStacks());
            if (!this.scale.get()) {
               while (var12.size() < 27) {
                  var12.add(ItemStack.EMPTY);
               }
            }

            int var13 = this.scale.get() ? (int)var12.stream().filter(var0 -> !var0.isEmpty()).count() : var12.size();
            int var14 = Math.max(1, (var13 - 1) / 9 + 1);
            int var15 = MathHelper.clamp(var13, 1, 9);
            int var16 = var15 * 18 + 4;
            int var17 = var14 * 18 + 4;
            int var18 = var11.getColor();
            int var19 = this.backgroundAlpha.get();
            int var20 = var19 << 24;
            var3.fill(var7, var8, var7 + var16, var8 + var17, var20);
            var3.fill(var7, var8 - 1, var7 + var16, var8, var18);
            int var21 = 0;

            for (ItemStack var23 : var12) {
               if (!this.scale.get() || !var23.isEmpty()) {
                  int var24 = var21 % 9;
                  int var25 = var21 / 9;
                  int var26 = var7 + 2 + var24 * 18;
                  int var27 = var8 + 2 + var25 * 18;
                  this.drawStack(var3, event.getTextRenderer(), var23, var26, var27);
                  if (this.isMouseOverSlot(event.getMouseX(), event.getMouseY(), var26, var27, var5)) {
                     var9 = var23;
                  }

                  var21++;
               }
            }

            if (var11.getOriginItemStackCount() > 1) {
               String var29 = "x" + var11.getOriginItemStackCount();
               int var30 = var7 + var16 + 2;
               int var31 = var8 + var17 - 9 - 2;
               var3.drawText(event.getTextRenderer(), var29, var30, var31, Color.GREEN.getPacked(), true);
            }

            var8 += var17 + this.spacing.get();
         }

         if (!var9.isEmpty()) {
            float var28 = 1.0F / var5;
            var4.pushMatrix();
            var4.scale(var28, var28);
            var3.drawItemTooltip(event.getTextRenderer(), var9, event.getMouseX(), event.getMouseY());
            var4.popMatrix();
         }

         var4.popMatrix();
      }
   }

   public void onMouseScroll(MouseScrollEvent event) {
      List<ShulkerBoxReader> var2 = this.collectReaders();
      if (!var2.isEmpty()) {
         float var3 = 0.0F;

         for (ShulkerBoxReader var5 : var2) {
            List<ItemStack> var6 = this.scale.get() ? var5.getCondensed() : var5.getStacks();
            int var7 = this.scale.get() ? (int)var6.stream().filter(var0 -> !var0.isEmpty()).count() : 27;
            int var8 = Math.max(1, (var7 - 1) / 9 + 1);
            var3 += var8 * 18 + 4 + this.spacing.get();
         }

         var3 += this.spacing.get().intValue();
         float var10 = this.compact.get().floatValue();
         float var11 = Math.min(-var3 + this.mc.getWindow().getScaledHeight() / var10, 0.0F);
         this.scrollOffset = (int)MathHelper.clamp(this.scrollOffset + Math.ceil(event.getVerticalAmount()) * 15.0, var11, 0.0);
      }
   }

   private List<ShulkerBoxReader> collectReaders() {
      List var1 = new ArrayList();

      for (ItemStack var3 : HeInvUtils.findAndMargeShulkerBox()) {
         ShulkerBoxReader var4 = new ShulkerBoxReader(var3);
         if (!var4.isEmpty()) {
            var1.add(var4);
         }
      }

      return var1;
   }

   private void drawStack(DrawContext drawContext, TextRenderer textRenderer, ItemStack stack, int x, int y) {
      if (!stack.isEmpty()) {
         drawContext.drawItem(stack, x, y);
         if (stack.getCount() > 999) {
            String var6 = "%.1fk".formatted(stack.getCount() / 1000.0F);
            drawContext.drawStackOverlay(textRenderer, stack, x, y, var6);
         } else {
            drawContext.drawStackOverlay(textRenderer, stack, x, y);
         }
      }
   }

   private boolean isMouseOverSlot(int mouseX, int mouseY, int slotX, int slotY, float scale) {
      int var6 = (int)(mouseX / scale);
      int var7 = (int)(mouseY / scale);
      return var6 >= slotX && var6 < slotX + 18 && var7 >= slotY && var7 < slotY + 18;
   }
}
