package com.xiaohe66.mc.meteor.lotus.modules;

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
import com.xiaohe66.mc.meteor.lotus.event.ContainerTooltipTextEvent;
import com.xiaohe66.mc.meteor.lotus.event.DrawMouseoverTooltipEvent;
import com.xiaohe66.mc.meteor.lotus.event.IsPointOverSlotEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.tooltip.BundleTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import org.joml.Vector2i;


public class BoxPreviewRenderer {
   private final Setting<Boolean> enabled;
   private final Setting<Keybind> pinKey;
   private final ItemStack[] containerStacks = new ItemStack[27];
   private Slot pinnedSlot = null;
   private boolean keyPressed = false;
   private final BoxPreviewRenderer.EntryGrid firstGrid = new BoxPreviewRenderer.EntryGrid();
   private final BoxPreviewRenderer.EntryGrid secondGrid = new BoxPreviewRenderer.EntryGrid();
   private int pinnedIndex = -1;

   public BoxPreviewRenderer(Setting<Boolean> var1, Setting<Keybind> var2) {
      this.enabled = var1;
      this.pinKey = var2;
   }

   public void cancelTooltip(ContainerTooltipTextEvent var1) {
      if (this.enabled.get() && MeteorClient.mc.currentScreen instanceof HandledScreen) {
         var1.cancel();
      }
   }

   public void onTooltipData(TooltipDataEvent var1) {
      if (this.enabled.get() && MeteorClient.mc.currentScreen instanceof HandledScreen) {
         ItemStack var2 = var1.itemStack;
         if (HeItemUtils.isShulkerBox(var2.getItem())) {
            if (Utils.hasItems(var2)) {
               Utils.getItemsInContainerItem(var2, this.containerStacks);
               var1.tooltipData = new ContainerTooltipComponent(this.containerStacks, Utils.getShulkerColor(var2));
            }
         } else {
            BundleContentsComponent var3 = (BundleContentsComponent)var2.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (var3 != null && !var3.isEmpty()) {
               var1.tooltipData = new BundleTooltipComponent(this.toArray(var3), var3);
            }
         }
      }
   }

   public void reset() {
      this.clearPin();
      this.keyPressed = false;
   }

   public void isPointOverSlot(IsPointOverSlotEvent var1) {
      if (!this.enabled.get()) {
         this.clearPin();
      } else if (this.pinnedSlot != null) {
         ScreenHandler var2 = MeteorClient.mc.player.currentScreenHandler;
         if (this.pinnedSlot.hasStack() && var2.slots.contains(this.pinnedSlot)) {
            var1.setResult(var1.getSlot() == this.pinnedSlot && var2.getCursorStack().isEmpty());
            var1.cancel();
         } else {
            this.clearPin();
         }
      }
   }

   public void drawPinned(DrawMouseoverTooltipEvent var1) {
      if (this.enabled.get() && this.pinnedSlot != null) {
         this.draw(var1.getDrawContext(), var1.getMouseX(), var1.getMouseY());
         var1.cancel();
      }
   }

   private void draw(DrawContext var1, int var2, int var3) {
      ItemStack var4 = this.pinnedSlot.getStack();
      if (!var4.isEmpty() && this.isValidStack(var4)) {
         this.drawTooltip(var1, this.firstGrid, var4);
         if (this.pinnedIndex >= 0) {
            ItemStack var5 = this.findStackByIndex(this.firstGrid, this.pinnedIndex);
            if (var5 != null && this.isValidStack(var5)) {
               this.drawTooltip(var1, this.secondGrid, var5);
            } else {
               this.pinnedIndex = -1;
            }
         }

         if (this.pinnedIndex < 0 || !this.drawHovered(var1, this.secondGrid, var2, var3) && !this.secondGrid.isPointInTooltip(var2, var3)) {
            this.drawHovered(var1, this.firstGrid, var2, var3);
         }
      } else {
         this.clearPin();
      }
   }

   private boolean isValidStack(ItemStack var1) {
      if (HeItemUtils.isShulkerBox(var1.getItem())) {
         return Utils.hasItems(var1);
      }

      BundleContentsComponent var2 = (BundleContentsComponent)var1.get(DataComponentTypes.BUNDLE_CONTENTS);
      return var2 != null && !var2.isEmpty();
   }

   public void updatePinned(int var1, int var2, Slot var3) {
      Keybind var4 = this.pinKey.get();
      boolean var5 = var4.isSet() && var4.isPressed();
      if (var5 && !this.keyPressed) {
         if (this.pinnedSlot == null) {
            if (var3 != null && var3.hasStack() && this.isValidStack(var3.getStack())) {
               this.pinnedSlot = var3;
               this.firstGrid.x = var1;
               this.firstGrid.y = var2;
            }
         } else if (this.pinnedIndex >= 0 && this.secondGrid.isPointInTooltip(var1, var2)) {
            this.pinnedIndex = -1;
         } else {
            BoxPreviewRenderer.PreviewEntry var6 = this.findRect(this.firstGrid, var1, var2);
            if (var6 != null && this.isValidStack(var6.stack())) {
               if (this.pinnedIndex == var6.index()) {
                  this.pinnedIndex = -1;
               } else {
                  this.pinnedIndex = var6.index();
                  this.secondGrid.x = var1;
                  this.secondGrid.y = var2;
               }
            } else {
               this.clearPin();
            }
         }
      }

      this.keyPressed = var5;
   }

   private void drawTooltip(DrawContext var1, BoxPreviewRenderer.EntryGrid var2, ItemStack var3) {
      TextRenderer var4 = MeteorClient.mc.textRenderer;
      BundleContentsComponent var5 = (BundleContentsComponent)var3.get(DataComponentTypes.BUNDLE_CONTENTS);
      boolean var6 = !HeItemUtils.isShulkerBox(var3.getItem()) && var5 != null && !var5.isEmpty();
      List var7 = new ArrayList();

      for (Text var9 : Screen.getTooltipFromItem(MeteorClient.mc, var3)) {
         var7.add(TooltipComponent.of(var9.asOrderedText()));
      }

      if (var6) {
         var7.add(new BundleTooltipComponent(this.toArray(var5), var5));
      } else {
         Utils.getItemsInContainerItem(var3, this.containerStacks);
         var7.add(new ContainerTooltipComponent(this.containerStacks, Utils.getShulkerColor(var3)));
      }

      TooltipPositioner var11 = (var1x, var2x, var3x, var4x, var5x, var6x) -> {
         int var7x = var2.x + 12;
         int var8 = var2.y - 12;
         if (var7x + var5x > var1x) {
            var7x = Math.max(var7x - 24 - var5x, 4);
         }

         if (var8 + var6x + 3 > var2x) {
            var8 = var2x - var6x - 3;
         }

         var2.tx = var7x;
         var2.ty = var8;
         var2.tw = var5x;
         var2.th = var6x;
         return new Vector2i(var7x, var8);
      };
      var1.drawTooltipImmediately(var4, var7, var2.x, var2.y, var11, (Identifier)var3.get(DataComponentTypes.TOOLTIP_STYLE));
      var2.rects.clear();
      int var12 = var2.ty;

      for (int var10 = 0; var10 < var7.size() - 1; var10++) {
         var12 += ((TooltipComponent)var7.get(var10)).getHeight(var4) + (var10 == 0 ? 2 : 0);
      }

      if (var6) {
         this.buildBundleGrid(var2, var5, var12);
      } else {
         this.buildShulkerGrid(var2, var2.tx + 8, var12 + 7);
      }
   }

   private void buildShulkerGrid(BoxPreviewRenderer.EntryGrid var1, int var2, int var3) {
      for (int var4 = 0; var4 < 3; var4++) {
         for (int var5 = 0; var5 < 9; var5++) {
            int var6 = var4 * 9 + var5;
            ItemStack var7 = this.containerStacks[var6];
            if (var7 != null && !var7.isEmpty()) {
               int var8 = var2 + var5 * 18;
               int var9 = var3 + var4 * 18;
               var1.rects.add(new BoxPreviewRenderer.PreviewEntry(var8, var9, 18, var8, var9, var6, var7));
            }
         }
      }
   }

   private void buildBundleGrid(BoxPreviewRenderer.EntryGrid var1, BundleContentsComponent var2, int var3) {
      for (int var4 = 0; var4 < var2.size(); var4++) {
         int var5 = var1.tx + 8 + var4 % 8 * 24;
         int var6 = var3 + 8 + var4 / 8 * 24;
         var1.rects.add(new BoxPreviewRenderer.PreviewEntry(var5, var6, 24, var5 + 4, var6 + 4, var4, var2.get(var4)));
      }
   }

   private boolean drawHovered(DrawContext var1, BoxPreviewRenderer.EntryGrid var2, int var3, int var4) {
      BoxPreviewRenderer.PreviewEntry var5 = this.findRect(var2, var3, var4);
      if (var5 == null) {
         return false;
      }

      var1.fill(var5.itemX(), var5.itemY(), var5.itemX() + 16, var5.itemY() + 16, -2130706433);
      var1.drawItemTooltip(MeteorClient.mc.textRenderer, var5.stack(), var3, var4);
      return true;
   }

   private BoxPreviewRenderer.PreviewEntry findRect(BoxPreviewRenderer.EntryGrid var1, int var2, int var3) {
      for (BoxPreviewRenderer.PreviewEntry var5 : var1.rects) {
         if (var2 >= var5.cellX() && var2 < var5.cellX() + var5.cellSize() && var3 >= var5.cellY() && var3 < var5.cellY() + var5.cellSize()) {
            return var5;
         }
      }

      return null;
   }

   private ItemStack findStackByIndex(BoxPreviewRenderer.EntryGrid var1, int var2) {
      for (BoxPreviewRenderer.PreviewEntry var4 : var1.rects) {
         if (var4.index() == var2) {
            return var4.stack();
         }
      }

      return null;
   }

   private ItemStack[] toArray(BundleContentsComponent var1) {
      ItemStack[] var2 = new ItemStack[var1.size()];
      int var3 = 0;

      for (ItemStack var5 : var1.iterate()) {
         var2[var3++] = var5;
      }

      return var2;
   }

   private void clearPin() {
      this.pinnedSlot = null;
      this.pinnedIndex = -1;
   }

   public void clearPreview() {
      this.clearPin();
      this.keyPressed = false;
   }

   static class EntryGrid {
      int x;
      int y;
      int tx;
      int ty;
      int tw;
      int th;
      final List<BoxPreviewRenderer.PreviewEntry> rects = new ArrayList<>();

      private EntryGrid() {
      }

      boolean isPointInTooltip(int var1, int var2) {
         return var1 >= this.tx && var1 < this.tx + this.tw && var2 >= this.ty && var2 < this.ty + this.th;
      }
   }

   record PreviewEntry(int cellX, int cellY, int cellSize, int itemX, int itemY, int index, ItemStack stack) {
   }
}
