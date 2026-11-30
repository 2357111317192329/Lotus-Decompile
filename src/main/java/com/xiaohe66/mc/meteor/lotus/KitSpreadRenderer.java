package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;

public class KitSpreadRenderer {
   private static final int SLOT_SIZE = 18;
   private static final int SLOT_PADDING = 2;
   protected final MinecraftClient client = MinecraftClient.getInstance();
   private final Setting<Integer> d;
   private final Setting<Integer> e;
   private final Setting<Integer> spacing;
   private final Setting<Double> scale;
   private final Setting<Boolean> compactMode;
   private final Setting<Integer> backgroundOpacity;
   private int scrollOffset = 0;
   private int screenSyncId = 0;

   public KitSpreadRenderer(
      Setting<Integer> setting, Setting<Integer> setting2, Setting<Integer> spacing, Setting<Double> scale, Setting<Boolean> compactMode, Setting<Integer> backgroundOpacity
   ) {
      this.d = setting;
      this.e = setting2;
      this.spacing = spacing;
      this.scale = scale;
      this.compactMode = compactMode;
      this.backgroundOpacity = backgroundOpacity;
   }

   public void a(ScreenRenderEvent event) {
      List<ShulkerBoxReader> shulkerBoxReaderList = this.a();
      if (!shulkerBoxReaderList.isEmpty()) {
         if (this.screenSyncId != this.client.player.currentScreenHandler.syncId) {
            this.scrollOffset = 0;
            this.screenSyncId = this.client.player.currentScreenHandler.syncId;
         }

         DrawContext drawContext = event.a();
         drawContext.createNewRootLayer();
         Matrix3x2fStack matrix3x2fStack = drawContext.getMatrices();
         matrix3x2fStack.pushMatrix();
         float floatValue = ((Double)this.scale.get()).floatValue();
         matrix3x2fStack.scale(floatValue, floatValue);
         float floatValue2 = this.scrollOffset / floatValue;
         int number = (Integer)this.e.get();
         int count = (Integer)this.d.get() + (int)floatValue2;
         ItemStack stack = ItemStack.EMPTY;

         for (ShulkerBoxReader shulkerBoxReader : shulkerBoxReaderList) {
            List<ItemStack> stacks = this.compactMode.get() ? shulkerBoxReader.h() : new ArrayList<>(shulkerBoxReader.k());
            if (!(Boolean)this.compactMode.get()) {
               while (stacks.size() < 27) {
                  stacks.add(ItemStack.EMPTY);
               }
            }

            int number2 = this.compactMode.get() ? (int)stacks.stream().filter(value -> !value.isEmpty()).count() : stacks.size();
            int number3 = Math.max(1, (number2 - 1) / 9 + 1);
            int number4 = MathHelper.clamp(number2, 1, 9);
            int number5 = number4 * 18 + 4;
            int number6 = number3 * 18 + 4;
            int number7 = shulkerBoxReader.l();
            int number8 = (Integer)this.backgroundOpacity.get();
            int number9 = number8 << 24;
            drawContext.fill(number, count, number + number5, count + number6, number9);
            drawContext.fill(number, count - 1, number + number5, count, number7);
            int index = 0;

            for (ItemStack stack2 : stacks) {
               if (!(Boolean)this.compactMode.get() || !stack2.isEmpty()) {
                  int number10 = index % 9;
                  int number11 = index / 9;
                  int number12 = number + 2 + number10 * 18;
                  int number13 = count + 2 + number11 * 18;
                  this.a(drawContext, event.b(), stack2, number12, number13);
                  if (this.a(event.c(), event.d(), number12, number13, floatValue)) {
                     stack = stack2;
                  }

                  index++;
               }
            }

            if (shulkerBoxReader.j() > 1) {
               String text = "x" + shulkerBoxReader.j();
               int number14 = number + number5 + 2;
               int number15 = count + number6 - 9 - 2;
               drawContext.drawText(event.b(), text, number14, number15, Color.GREEN.getPacked(), true);
            }

            count += number6 + this.spacing.get();
         }

         if (!stack.isEmpty()) {
            float floatValue3 = 1.0F / floatValue;
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.scale(floatValue3, floatValue3);
            drawContext.drawItemTooltip(event.b(), stack, event.c(), event.d());
            matrix3x2fStack.popMatrix();
         }

         matrix3x2fStack.popMatrix();
      }
   }

   public void a(MouseScrollEvent event) {
      List<ShulkerBoxReader> shulkerBoxReaderList = this.a();
      if (!shulkerBoxReaderList.isEmpty()) {
         float total = 0.0F;

         for (ShulkerBoxReader shulkerBoxReader : shulkerBoxReaderList) {
            List<ItemStack> stacks = this.compactMode.get() ? shulkerBoxReader.h() : shulkerBoxReader.k();
            int number = this.compactMode.get() ? (int)stacks.stream().filter(value -> !value.isEmpty()).count() : 27;
            int number2 = Math.max(1, (number - 1) / 9 + 1);
            total += number2 * 18 + 4 + this.spacing.get();
         }

         total += ((Integer)this.spacing.get()).intValue();
         float floatValue = ((Double)this.scale.get()).floatValue();
         float floatValue2 = Math.min(-total + this.client.getWindow().getScaledHeight() / floatValue, 0.0F);
         this.scrollOffset = (int)MathHelper.clamp(this.scrollOffset + Math.ceil(event.a()) * 15.0, floatValue2, 0.0);
      }
   }

   private List<ShulkerBoxReader> a() {
      ArrayList items = new ArrayList();

      for (ItemStack stack : HeInvUtils.b()) {
         ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);
         if (!shulkerBoxReader.a()) {
            items.add(shulkerBoxReader);
         }
      }

      return items;
   }

   private void a(DrawContext drawContext, TextRenderer textRenderer, ItemStack stack, int number, int number2) {
      if (!stack.isEmpty()) {
         drawContext.drawItem(stack, number, number2);
         if (stack.getCount() > 999) {
            String text = "%.1fk".formatted(stack.getCount() / 1000.0F);
            drawContext.drawStackOverlay(textRenderer, stack, number, number2, text);
         } else {
            drawContext.drawStackOverlay(textRenderer, stack, number, number2);
         }
      }
   }

   private boolean a(int number, int number2, int number3, int number4, float floatValue) {
      int number5 = (int)(number / floatValue);
      int number6 = (int)(number2 / floatValue);
      return number5 >= number3 && number5 < number3 + 18 && number6 >= number4 && number6 < number4 + 18;
   }
}
