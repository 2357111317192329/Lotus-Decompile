package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.tooltip.BundleTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Vector2i;

public class BoxPreviewRenderer {
   private final Setting<Boolean> showBoxPreview;
   private final Setting<Keybind> pinKey;
   private final ItemStack[] stacks = new ItemStack[27];
   private Slot slot = null;
   private boolean pinKeyWasPressed = false;
   private final BoxPreviewLayout boxPreviewLayout = new BoxPreviewLayout();
   private final BoxPreviewLayout boxPreviewLayout2 = new BoxPreviewLayout();
   private int selectedSlotIndex = -1;

   public BoxPreviewRenderer(Setting<Boolean> showBoxPreview, Setting<Keybind> pinKey) {
      this.showBoxPreview = showBoxPreview;
      this.pinKey = pinKey;
   }

   public void a(ContainerTooltipTextEvent event) {
      if ((Boolean)this.showBoxPreview.get() && MeteorClient.mc.currentScreen instanceof HandledScreen) {
         event.e();
      }
   }

   public void a(TooltipDataEvent event) {
      if ((Boolean)this.showBoxPreview.get() && MeteorClient.mc.currentScreen instanceof HandledScreen) {
         ItemStack stack = event.itemStack;
         if (HeItemUtils.a(stack.getItem())) {
            if (Utils.hasItems(stack)) {
               Utils.getItemsInContainerItem(stack, this.stacks);
               event.tooltipData = new ContainerTooltipComponent(this.stacks, Utils.getShulkerColor(stack));
            }
         } else {
            BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (bundleContentsComponent != null && !bundleContentsComponent.isEmpty()) {
               event.tooltipData = new BundleTooltipComponent(this.a(bundleContentsComponent), bundleContentsComponent);
            }
         }
      }
   }

   public void a() {
      this.c();
      this.pinKeyWasPressed = false;
   }

   public void a(IsPointOverSlotEvent event) {
      if (!(Boolean)this.showBoxPreview.get()) {
         this.c();
      } else if (this.slot != null) {
         ScreenHandler screenHandler = MeteorClient.mc.player.currentScreenHandler;
         if (this.slot.hasStack() && screenHandler.slots.contains(this.slot)) {
            event.b(event.a() == this.slot && screenHandler.getCursorStack().isEmpty());
            event.e();
         } else {
            this.c();
         }
      }
   }

   public void a(DrawMouseoverTooltipEvent event) {
      if ((Boolean)this.showBoxPreview.get() && this.slot != null) {
         this.a(event.a(), event.b(), event.c());
         event.e();
      }
   }

   private void a(DrawContext drawContext, int number, int number2) {
      ItemStack stack = this.slot.getStack();
      if (!stack.isEmpty() && this.a(stack)) {
         this.a(drawContext, this.boxPreviewLayout, stack);
         if (this.selectedSlotIndex >= 0) {
            ItemStack stack2 = this.a(this.boxPreviewLayout, this.selectedSlotIndex);
            if (stack2 != null && this.a(stack2)) {
               this.a(drawContext, this.boxPreviewLayout2, stack2);
            } else {
               this.selectedSlotIndex = -1;
            }
         }

         if (this.selectedSlotIndex < 0 || !this.a(drawContext, this.boxPreviewLayout2, number, number2) && !this.boxPreviewLayout2.a(number, number2)) {
            this.a(drawContext, this.boxPreviewLayout, number, number2);
         }
      } else {
         this.c();
      }
   }

   private boolean a(ItemStack stack) {
      if (HeItemUtils.a(stack.getItem())) {
         return Utils.hasItems(stack);
      } else {
         BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
         return bundleContentsComponent != null && !bundleContentsComponent.isEmpty();
      }
   }

   public void a(int number, int number2, Slot slot) {
      Keybind keybind = (Keybind)this.pinKey.get();
      boolean condition = keybind.isSet() && keybind.isPressed();
      if (condition && !this.pinKeyWasPressed) {
         if (this.slot == null) {
            if (slot != null && slot.hasStack() && this.a(slot.getStack())) {
               this.slot = slot;
               this.boxPreviewLayout.a = number;
               this.boxPreviewLayout.b = number2;
            }
         } else if (this.selectedSlotIndex >= 0 && this.boxPreviewLayout2.a(number, number2)) {
            this.selectedSlotIndex = -1;
         } else {
            BoxPreviewItemCell boxPreviewItemCell = this.b(this.boxPreviewLayout, number, number2);
            if (boxPreviewItemCell != null && this.a(boxPreviewItemCell.h())) {
               if (this.selectedSlotIndex == boxPreviewItemCell.g()) {
                  this.selectedSlotIndex = -1;
               } else {
                  this.selectedSlotIndex = boxPreviewItemCell.g();
                  this.boxPreviewLayout2.a = number;
                  this.boxPreviewLayout2.b = number2;
               }
            } else {
               this.c();
            }
         }
      }

      this.pinKeyWasPressed = condition;
   }

   private void a(DrawContext drawContext, BoxPreviewLayout boxPreviewLayout3, ItemStack stack) {
      TextRenderer textRenderer = MeteorClient.mc.textRenderer;
      BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
      boolean condition = !HeItemUtils.a(stack.getItem()) && bundleContentsComponent != null && !bundleContentsComponent.isEmpty();
      ArrayList items = new ArrayList();

      for (Text text : Screen.getTooltipFromItem(MeteorClient.mc, stack)) {
         items.add(TooltipComponent.of(text.asOrderedText()));
      }

      if (condition) {
         items.add(new BundleTooltipComponent(this.a(bundleContentsComponent), bundleContentsComponent));
      } else {
         Utils.getItemsInContainerItem(stack, this.stacks);
         items.add(new ContainerTooltipComponent(this.stacks, Utils.getShulkerColor(stack)));
      }

      TooltipPositioner tooltipPositioner = (value, value2, value3, value4, value5, value6) -> {
         int number = boxPreviewLayout3.a + 12;
         int number2 = boxPreviewLayout3.b - 12;
         if (number + value5 > value) {
            number = Math.max(number - 24 - value5, 4);
         }

         if (number2 + value6 + 3 > value2) {
            number2 = value2 - value6 - 3;
         }

         boxPreviewLayout3.c = number;
         boxPreviewLayout3.d = number2;
         boxPreviewLayout3.e = value5;
         boxPreviewLayout3.f = value6;
         return new Vector2i(number, number2);
      };
      drawContext.drawTooltipImmediately(textRenderer, items, boxPreviewLayout3.a, boxPreviewLayout3.b, tooltipPositioner, (Identifier)stack.get(DataComponentTypes.TOOLTIP_STYLE));
      boxPreviewLayout3.boxPreviewItemCellList.clear();
      int count = boxPreviewLayout3.d;

      for (int index = 0; index < items.size() - 1; index++) {
         count += ((TooltipComponent)items.get(index)).getHeight(textRenderer) + (index == 0 ? 2 : 0);
      }

      if (condition) {
         this.a(boxPreviewLayout3, bundleContentsComponent, count);
      } else {
         this.a(boxPreviewLayout3, boxPreviewLayout3.c + 8, count + 7);
      }
   }

   private void a(BoxPreviewLayout boxPreviewLayout3, int number, int number2) {
      for (int index = 0; index < 3; index++) {
         for (int index2 = 0; index2 < 9; index2++) {
            int number3 = index * 9 + index2;
            ItemStack stack = this.stacks[number3];
            if (stack != null && !stack.isEmpty()) {
               int number4 = number + index2 * 18;
               int number5 = number2 + index * 18;
               boxPreviewLayout3.boxPreviewItemCellList.add(new BoxPreviewItemCell(number4, number5, 18, number4, number5, number3, stack));
            }
         }
      }
   }

   private void a(BoxPreviewLayout boxPreviewLayout3, BundleContentsComponent bundleContentsComponent, int number) {
      for (int index = 0; index < bundleContentsComponent.size(); index++) {
         int number2 = boxPreviewLayout3.c + 8 + index % 8 * 24;
         int number3 = number + 8 + index / 8 * 24;
         boxPreviewLayout3.boxPreviewItemCellList.add(new BoxPreviewItemCell(number2, number3, 24, number2 + 4, number3 + 4, index, bundleContentsComponent.get(index)));
      }
   }

   private boolean a(DrawContext drawContext, BoxPreviewLayout boxPreviewLayout3, int number, int number2) {
      BoxPreviewItemCell boxPreviewItemCell = this.b(boxPreviewLayout3, number, number2);
      if (boxPreviewItemCell == null) {
         return false;
      } else {
         drawContext.fill(boxPreviewItemCell.e(), boxPreviewItemCell.f(), boxPreviewItemCell.e() + 16, boxPreviewItemCell.f() + 16, -2130706433);
         drawContext.drawItemTooltip(MeteorClient.mc.textRenderer, boxPreviewItemCell.h(), number, number2);
         return true;
      }
   }

   private BoxPreviewItemCell b(BoxPreviewLayout boxPreviewLayout3, int number, int number2) {
      for (BoxPreviewItemCell boxPreviewItemCell : boxPreviewLayout3.boxPreviewItemCellList) {
         if (number >= boxPreviewItemCell.b() && number < boxPreviewItemCell.b() + boxPreviewItemCell.d() && number2 >= boxPreviewItemCell.c() && number2 < boxPreviewItemCell.c() + boxPreviewItemCell.d()) {
            return boxPreviewItemCell;
         }
      }

      return null;
   }

   private ItemStack a(BoxPreviewLayout boxPreviewLayout3, int number) {
      for (BoxPreviewItemCell boxPreviewItemCell : boxPreviewLayout3.boxPreviewItemCellList) {
         if (boxPreviewItemCell.g() == number) {
            return boxPreviewItemCell.h();
         }
      }

      return null;
   }

   private ItemStack[] a(BundleContentsComponent bundleContentsComponent) {
      ItemStack[] stacks2 = new ItemStack[bundleContentsComponent.size()];
      int index = 0;

      for (ItemStack stack : bundleContentsComponent.iterate()) {
         stacks2[index++] = stack;
      }

      return stacks2;
   }

   private void c() {
      this.slot = null;
      this.selectedSlotIndex = -1;
   }

   public void b() {
      this.c();
      this.pinKeyWasPressed = false;
   }
}
