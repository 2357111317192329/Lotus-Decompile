package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;

public class AutoMapCopy extends StepModule {
   private static final int unusedSlot1 = 0;
   private static final int unusedSlot2 = 1;
   private static final int unusedSlot3 = 2;
   private int bundleToCopy;
   private int copiedBundle1;
   private int copiedBundle2;

   public AutoMapCopy() {
      super("M地图画复制", "复制收纳袋中的地图画。要求: 背包有3个收纳袋(1个待复制袋+2个已复制袋); 空地图数量足够。", 3);
      this.addStep(Steps.NEXT, this::checkCopy);
      this.addStep(Steps.USE, this::craftCopy);
   }

   @Override
   protected boolean useQuickStopKeybind() {
      return true;
   }

   @Override
   public void onActivate() {
      this.bundleToCopy = -1;
      this.copiedBundle1 = -1;
      this.copiedBundle2 = -1;
      this.validate();
   }

   private void validate() {
      boolean var1 = this.identifyBundles();
      if (!var1) {
         this.toggle();
      } else {
         PlayerInventory var2 = this.getPlayerInventory();
         int var3 = 0;
         int var4 = 0;

         for (int var5 = 0; var5 < 36; var5++) {
            ItemStack var6 = var2.getStack(var5);
            if (var6.getItem() == Items.MAP) {
               var4 += var6.getCount();
            } else if (var6.getItem() == Items.FILLED_MAP) {
               if (var6.getCount() == 1) {
                  var3++;
               } else if (var6.getCount() > 2) {
                  this.warning("背包中存在数量大于2的地图画, 请先整理背包");
                  this.toggle();
                  return;
               }
            }
         }

         int var7 = this.filledMapCountInBundle(this.bundleToCopy) + var3;
         if (var7 == 0) {
            this.warning("没有需要复制的地图画");
            this.toggle();
         } else if (var4 < var7) {
            this.warning("空地图数量不足, 需要[%s]个, 只有[%s]个", var7, var4);
            this.toggle();
         } else if (this.getFirstEmptySlot() == -1) {
            this.warning("背包需要至少1个空位");
            this.toggle();
         } else {
            this.warning("检查完成, 待复制[%s]张地图画", var7);
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               this.step = Steps.NEXT;
            } else {
               HeInvUtils.closeCurScreen();
               this.delayNext(Steps.NEXT);
            }
         }
      }
   }

   private void checkCopy() {
      ItemStack var1 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP && var0.getCount() == 2);
      if (!var1.isEmpty()) {
         this.distributeMaps(this.getCurPlayerSlot());
      } else {
         ItemStack var2 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP && var0.getCount() == 1);
         if (!var2.isEmpty()) {
            this.step = Steps.USE;
         } else {
            int var3 = this.filledMapCountInBundle(this.bundleToCopy);
            if (var3 <= 0) {
               this.warning("地图画全部复制完成");
               this.finish();
            } else {
               int var4 = this.getFirstEmptySlot();
               if (var4 == -1) {
                  this.warning("背包没有空位, 复制中断");
                  this.finish();
               } else {
                  this.moveOneOut(var4);
               }
            }
         }
      }
   }

   private void craftCopy() {
      if (this.ensureInventoryScreen()) {
         PlayerScreenHandler var1 = this.mc.player.playerScreenHandler;
         ItemStack var2 = var1.getSlot(0).getStack();
         if (!var2.isEmpty()) {
            InvUtils.shiftClick().slotId(0);
         } else if (var1.getSlot(1).getStack().isEmpty()) {
            ItemStack var3 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP && var0.getCount() == 1);
            if (var3.isEmpty()) {
               this.step = Steps.NEXT;
               return;
            }

            this.moveToContainerSlot(this.getCurPlayerSlot(), 1);
         } else if (var1.getSlot(2).getStack().isEmpty()) {
            ItemStack var4 = this.findPlayerStack(stack -> stack.getItem() == Items.MAP);
            if (var4.isEmpty()) {
               this.warning("空地图不足, 复制中断");
               this.finish();
               return;
            }

            this.moveToContainerSlot(this.getCurPlayerSlot(), 2);
         }

         this.setDelay();
      }
   }

   private void moveToContainerSlot(int slot, int containerSlotId) {
      int var3 = this.mc.player.currentScreenHandler.syncId;
      this.mc.interactionManager.clickSlot(var3, SlotUtils.indexToId(slot), 0, SlotActionType.PICKUP, this.mc.player);
      this.mc.interactionManager.clickSlot(var3, containerSlotId, 0, SlotActionType.PICKUP, this.mc.player);
   }

   private void distributeMaps(int slot) {
      if (this.ensureInventoryScreen()) {
         if (this.bundleSize(this.copiedBundle1) < 64 && this.bundleSize(this.copiedBundle2) < 64) {
            int var2 = this.mc.player.currentScreenHandler.syncId;
            int var3 = SlotUtils.indexToId(slot);
            this.mc.interactionManager.clickSlot(var2, var3, 1, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(var2, SlotUtils.indexToId(this.copiedBundle1), 0, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(var2, var3, 0, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(var2, SlotUtils.indexToId(this.copiedBundle2), 0, SlotActionType.PICKUP, this.mc.player);
            this.setDelay();
         } else {
            this.warning("已复制袋已满, 复制中断");
            this.finish();
         }
      }
   }

   private void moveOneOut(int slot) {
      if (this.ensureInventoryScreen()) {
         HeInvUtils.moveOneFromSlot(SlotUtils.indexToId(this.bundleToCopy), SlotUtils.indexToId(slot));
         this.setDelay();
      }
   }

   private boolean ensureInventoryScreen() {
      if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
         if (!(this.mc.currentScreen instanceof InventoryScreen)) {
            this.mc.setScreen(new InventoryScreen(this.mc.player));
         }

         return true;
      } else {
         HeInvUtils.closeCurScreen();
         this.setDelay();
         return false;
      }
   }

   private boolean identifyBundles() {
      PlayerInventory var1 = this.getPlayerInventory();
      List var2 = new ArrayList();

      for (int var3 = 0; var3 < 36; var3++) {
         if (var1.getStack(var3).getItem() instanceof BundleItem) {
            var2.add(var3);
         }
      }

      if (var2.size() != 3) {
         this.warning("需要3个收纳袋(1个待复制袋+2个已复制袋), 当前有[%s]个", var2.size());
         return false;
      }

      int var15 = (Integer)var2.get(0);
      int var4 = (Integer)var2.get(1);
      int var5 = (Integer)var2.get(2);
      Set var6 = this.bundleSet(var1.getStack(var15));
      Set var7 = this.bundleSet(var1.getStack(var4));
      Set var8 = this.bundleSet(var1.getStack(var5));
      int var9 = this.intersectionCount(var6, var7);
      int var10 = this.intersectionCount(var6, var8);
      int var11 = this.intersectionCount(var7, var8);
      if (var9 <= 0 && var10 <= 0 && var11 <= 0) {
         boolean var12 = var6.isEmpty();
         boolean var13 = var7.isEmpty();
         boolean var14 = var8.isEmpty();
         if ((var12 ? 1 : 0) + (var13 ? 1 : 0) + (var14 ? 1 : 0) == 2) {
            if (!var12) {
               this.bundleToCopy = var15;
               this.copiedBundle1 = var4;
               this.copiedBundle2 = var5;
            } else if (!var13) {
               this.bundleToCopy = var4;
               this.copiedBundle1 = var15;
               this.copiedBundle2 = var5;
            } else {
               this.bundleToCopy = var5;
               this.copiedBundle1 = var15;
               this.copiedBundle2 = var4;
            }

            return true;
         } else {
            this.warning("无法判断收纳袋的类型, 请确保2个已复制袋中有相同的地图画");
            return false;
         }
      } else {
         if (var9 >= var10 && var9 >= var11) {
            this.copiedBundle1 = var15;
            this.copiedBundle2 = var4;
            this.bundleToCopy = var5;
         } else if (var10 >= var11) {
            this.copiedBundle1 = var15;
            this.copiedBundle2 = var5;
            this.bundleToCopy = var4;
         } else {
            this.copiedBundle1 = var4;
            this.copiedBundle2 = var5;
            this.bundleToCopy = var15;
         }

         return true;
      }
   }

   private Set<Object> bundleSet(ItemStack stack) {
      Set var2 = new HashSet();
      BundleContentsComponent var3 = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
      if (var3 != null) {
         for (ItemStack var5 : var3.iterate()) {
            var2.add(var5.getItem() == Items.FILLED_MAP ? var5.get(DataComponentTypes.MAP_ID) : var5.getItem());
         }
      }

      return var2;
   }

   private int intersectionCount(Set<Object> set1, Set<Object> set2) {
      int var3 = 0;

      for (Object var5 : set1) {
         if (set2.contains(var5)) {
            var3++;
         }
      }

      return var3;
   }

   private int filledMapCountInBundle(int slot) {
      BundleContentsComponent var2 = (BundleContentsComponent)this.getItemStack(slot).get(DataComponentTypes.BUNDLE_CONTENTS);
      if (var2 == null) {
         return 0;
      }

      int var3 = 0;

      for (ItemStack var5 : var2.iterate()) {
         if (var5.getItem() == Items.FILLED_MAP) {
            var3 += var5.getCount();
         }
      }

      return var3;
   }

   private int bundleSize(int slot) {
      BundleContentsComponent var2 = (BundleContentsComponent)this.getItemStack(slot).get(DataComponentTypes.BUNDLE_CONTENTS);
      if (var2 == null) {
         return 0;
      }

      int var3 = 0;

      for (ItemStack var5 : var2.iterate()) {
         var3 += var5.getCount();
      }

      return var3;
   }

   private void finish() {
      HeInvUtils.closeCurScreen();
      if (this.mc.currentScreen != null) {
         this.mc.currentScreen.close();
      }

      this.toggle();
   }

   private static String getName(ItemStack stack) {
      Text var1 = stack.getCustomName();
      return var1 == null ? Names.get(stack) : var1.getString();
   }
}
