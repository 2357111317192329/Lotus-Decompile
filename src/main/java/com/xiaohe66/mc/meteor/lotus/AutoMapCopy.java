package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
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

public class AutoMapCopy extends StepModule {
   private static final int FIRST_BUNDLE_INDEX = 0;
   private static final int SECOND_BUNDLE_INDEX = 1;
   private static final int THIRD_BUNDLE_INDEX = 2;
   private int sourceBundleSlot;
   private int firstOutputBundleSlot;
   private int secondOutputBundleSlot;

   public AutoMapCopy() {
      super("M地图画复制", "复制收纳袋中的地图画。要求: 背包有3个收纳袋(1个待复制袋+2个已复制袋); 空地图数量足够。", 3);
      this.a(Steps.NEXT, this::x);
      this.a(Steps.USE, this::C);
   }

   @Override
   protected boolean a() {
      return true;
   }

   public void onActivate() {
      this.sourceBundleSlot = -1;
      this.firstOutputBundleSlot = -1;
      this.secondOutputBundleSlot = -1;
      this.w();
   }

   private void w() {
      boolean condition = this.E();
      if (!condition) {
         this.toggle();
      } else {
         PlayerInventory inventory = this.e();
         int index = 0;
         int count = 0;

         for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
            ItemStack stack = inventory.getStack(slotIndex);
            if (stack.getItem() == Items.MAP) {
               count += stack.getCount();
            } else if (stack.getItem() == Items.FILLED_MAP) {
               if (stack.getCount() == 1) {
                  index++;
               } else if (stack.getCount() > 2) {
                  this.warning("背包中存在数量大于2的地图画, 请先整理背包", new Object[0]);
                  this.toggle();
                  return;
               }
            }
         }

         int number = this.h(this.sourceBundleSlot) + index;
         if (number == 0) {
            this.warning("没有需要复制的地图画", new Object[0]);
            this.toggle();
         } else if (count < number) {
            this.warning("空地图数量不足, 需要[%s]个, 只有[%s]个", new Object[]{number, count});
            this.toggle();
         } else if (this.p() == -1) {
            this.warning("背包需要至少1个空位", new Object[0]);
            this.toggle();
         } else {
            this.warning("检查完成, 待复制[%s]张地图画", new Object[]{number});
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               this.currentStep = Steps.NEXT;
            } else {
               HeInvUtils.a();
               this.c(Steps.NEXT);
            }
         }
      }
   }

   private void x() {
      ItemStack stack = this.a((java.util.function.Predicate<ItemStack>) value -> value.getItem() == Items.FILLED_MAP && value.getCount() == 2);
      if (!stack.isEmpty()) {
         this.f(this.t());
      } else {
         ItemStack stack2 = this.a((java.util.function.Predicate<ItemStack>) value2 -> value2.getItem() == Items.FILLED_MAP && value2.getCount() == 1);
         if (!stack2.isEmpty()) {
            this.currentStep = Steps.USE;
         } else {
            int number = this.h(this.sourceBundleSlot);
            if (number <= 0) {
               this.warning("地图画全部复制完成", new Object[0]);
               this.F();
            } else {
               int number2 = this.p();
               if (number2 == -1) {
                  this.warning("背包没有空位, 复制中断", new Object[0]);
                  this.F();
               } else {
                  this.g(number2);
               }
            }
         }
      }
   }

   private void C() {
      if (this.D()) {
         PlayerScreenHandler playerHandler = this.mc.player.playerScreenHandler;
         ItemStack stack = playerHandler.getSlot(0).getStack();
         if (!stack.isEmpty()) {
            InvUtils.shiftClick().slotId(0);
         } else if (playerHandler.getSlot(1).getStack().isEmpty()) {
            ItemStack stack2 = this.a((java.util.function.Predicate<ItemStack>) value -> value.getItem() == Items.FILLED_MAP && value.getCount() == 1);
            if (stack2.isEmpty()) {
               this.currentStep = Steps.NEXT;
               return;
            }

            this.a(this.t(), 1);
         } else if (playerHandler.getSlot(2).getStack().isEmpty()) {
            ItemStack stack3 = this.a((java.util.function.Predicate<ItemStack>) value2 -> value2.getItem() == Items.MAP);
            if (stack3.isEmpty()) {
               this.warning("空地图不足, 复制中断", new Object[0]);
               this.F();
               return;
            }

            this.a(this.t(), 2);
         }

         this.l();
      }
   }

   private void a(int slotIndex, int number) {
      int number2 = this.mc.player.currentScreenHandler.syncId;
      this.mc.interactionManager.clickSlot(number2, SlotUtils.indexToId(slotIndex), 0, SlotActionType.PICKUP, this.mc.player);
      this.mc.interactionManager.clickSlot(number2, number, 0, SlotActionType.PICKUP, this.mc.player);
   }

   private void f(int slotIndex) {
      if (this.D()) {
         if (this.i(this.firstOutputBundleSlot) < 64 && this.i(this.secondOutputBundleSlot) < 64) {
            int number = this.mc.player.currentScreenHandler.syncId;
            int number2 = SlotUtils.indexToId(slotIndex);
            this.mc.interactionManager.clickSlot(number, number2, 1, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(number, SlotUtils.indexToId(this.firstOutputBundleSlot), 0, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(number, number2, 0, SlotActionType.PICKUP, this.mc.player);
            this.mc.interactionManager.clickSlot(number, SlotUtils.indexToId(this.secondOutputBundleSlot), 0, SlotActionType.PICKUP, this.mc.player);
            this.l();
         } else {
            this.warning("已复制袋已满, 复制中断", new Object[0]);
            this.F();
         }
      }
   }

   private void g(int slotIndex) {
      if (this.D()) {
         HeInvUtils.d(SlotUtils.indexToId(this.sourceBundleSlot), SlotUtils.indexToId(slotIndex));
         this.l();
      }
   }

   private boolean D() {
      if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
         if (!(this.mc.currentScreen instanceof InventoryScreen)) {
            this.mc.setScreen(new InventoryScreen(this.mc.player));
         }

         return true;
      } else {
         HeInvUtils.a();
         this.l();
         return false;
      }
   }

   private boolean E() {
      PlayerInventory inventory = this.e();
      ArrayList items = new ArrayList();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         if (inventory.getStack(slotIndex).getItem() instanceof BundleItem) {
            items.add(slotIndex);
         }
      }

      if (items.size() != 3) {
         this.warning("需要3个收纳袋(1个待复制袋+2个已复制袋), 当前有[%s]个", new Object[]{items.size()});
         return false;
      } else {
         int slotIndex2 = (Integer)items.get(0);
         int slotIndex3 = (Integer)items.get(1);
         int slotIndex4 = (Integer)items.get(2);
         Set elements = this.a(inventory.getStack(slotIndex2));
         Set elements2 = this.a(inventory.getStack(slotIndex3));
         Set elements3 = this.a(inventory.getStack(slotIndex4));
         int number = this.a(elements, elements2);
         int number2 = this.a(elements, elements3);
         int number3 = this.a(elements2, elements3);
         if (number <= 0 && number2 <= 0 && number3 <= 0) {
            boolean empty = elements.isEmpty();
            boolean empty2 = elements2.isEmpty();
            boolean empty3 = elements3.isEmpty();
            if ((empty ? 1 : 0) + (empty2 ? 1 : 0) + (empty3 ? 1 : 0) == 2) {
               if (!empty) {
                  this.sourceBundleSlot = slotIndex2;
                  this.firstOutputBundleSlot = slotIndex3;
                  this.secondOutputBundleSlot = slotIndex4;
               } else if (!empty2) {
                  this.sourceBundleSlot = slotIndex3;
                  this.firstOutputBundleSlot = slotIndex2;
                  this.secondOutputBundleSlot = slotIndex4;
               } else {
                  this.sourceBundleSlot = slotIndex4;
                  this.firstOutputBundleSlot = slotIndex2;
                  this.secondOutputBundleSlot = slotIndex3;
               }

               return true;
            } else {
               this.warning("无法判断收纳袋的类型, 请确保2个已复制袋中有相同的地图画", new Object[0]);
               return false;
            }
         } else {
            if (number >= number2 && number >= number3) {
               this.firstOutputBundleSlot = slotIndex2;
               this.secondOutputBundleSlot = slotIndex3;
               this.sourceBundleSlot = slotIndex4;
            } else if (number2 >= number3) {
               this.firstOutputBundleSlot = slotIndex2;
               this.secondOutputBundleSlot = slotIndex4;
               this.sourceBundleSlot = slotIndex3;
            } else {
               this.firstOutputBundleSlot = slotIndex3;
               this.secondOutputBundleSlot = slotIndex4;
               this.sourceBundleSlot = slotIndex2;
            }

            return true;
         }
      }
   }

   private Set<Object> a(ItemStack stack) {
      HashSet elements = new HashSet();
      BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
      if (bundleContentsComponent != null) {
         for (ItemStack stack2 : bundleContentsComponent.iterate()) {
            elements.add(stack2.getItem() == Items.FILLED_MAP ? stack2.get(DataComponentTypes.MAP_ID) : stack2.getItem());
         }
      }

      return elements;
   }

   private int a(Set<Object> values, Set<Object> values2) {
      int index = 0;

      for (Object value : values) {
         if (values2.contains(value)) {
            index++;
         }
      }

      return index;
   }

   private int h(int number) {
      BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)this.a(number).get(DataComponentTypes.BUNDLE_CONTENTS);
      if (bundleContentsComponent == null) {
         return 0;
      } else {
         int count = 0;

         for (ItemStack stack : bundleContentsComponent.iterate()) {
            if (stack.getItem() == Items.FILLED_MAP) {
               count += stack.getCount();
            }
         }

         return count;
      }
   }

   private int i(int number) {
      BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)this.a(number).get(DataComponentTypes.BUNDLE_CONTENTS);
      if (bundleContentsComponent == null) {
         return 0;
      } else {
         int count = 0;

         for (ItemStack stack : bundleContentsComponent.iterate()) {
            count += stack.getCount();
         }

         return count;
      }
   }

   private void F() {
      HeInvUtils.a();
      if (this.mc.currentScreen != null) {
         this.mc.currentScreen.close();
      }

      this.toggle();
   }

   private static String b(ItemStack stack) {
      Text text = stack.getCustomName();
      return text == null ? Names.get(stack) : text.getString();
   }
}
