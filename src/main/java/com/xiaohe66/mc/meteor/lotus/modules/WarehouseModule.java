package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.Set;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;

public class WarehouseModule extends WalkModule {
   public static final Set<Item> PICKAXES = Set.of(Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);

   public WarehouseModule(String title, String description) {
      super(title, description);
   }

   protected void putKit(StoragePos pos) {
      ShulkerBoxReader var2 = this.findShulkerInPlayer(ShulkerBoxReader::isEmpty);
      if (var2 == null) {
         this.closeNext(Steps.NEXT);
      } else if (this.notInOperationRange(pos)) {
         this.gotoBtnPos(pos, "<存kit>距离不够，尝试移动", Steps.PUT_EMPTY_KIT);
      } else {
         this.openChest(pos.getPutPos(), var1 -> {
            if (this.isContainerFull()) {
               this.breakStep("<存kit>箱满，无法存放");
            } else {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               this.delayCloseNext(Steps.NEXT);
            }
         });
      }
   }

   protected void takeEmptyKit(StoragePos pos, int count) {
      int var3 = 0;

      for (int var4 = 0; var4 < 36; var4++) {
         ItemStack var5 = this.getItemStack(var4);
         if (HeItemUtils.isShulkerBox(var5.getItem())) {
            ShulkerBoxReader var6 = new ShulkerBoxReader(var5);
            if (var6.isEmpty()) {
               var3++;
            }
         }
      }

      if (var3 >= count) {
         this.closeNext(Steps.PLACE_EMPTY_KIT);
      } else if (this.notInOperationRange(pos)) {
         this.gotoBtnPos(pos, "<拿空盒>距离不够，尝试移动", Steps.TAKE_EMPTY_KIT);
      } else {
         this.openChest(pos.getTakePos(), var1 -> {
            ShulkerBoxReader var2 = this.findShulkerInScreen(ShulkerBoxReader::isEmpty);
            if (var2 != null) {
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.setDelay();
            } else {
               this.error("<空盒箱>缺少空盒子");
               this.toggle();
            }
         });
      }
   }

   protected void placeEmptyKit(StoragePos pos) {
      BlockState var2 = this.mc.world.getBlockState(pos.getKitPos());
      if (var2.getBlock() instanceof ShulkerBoxBlock) {
         this.step = Steps.PUT_ITEM;
      } else if (!var2.isAir()) {
         this.breakStep("<位置>被占用: " + Names.get(pos.getItem().getItem()));
      } else {
         ShulkerBoxReader var3 = this.findShulkerInPlayer(ShulkerBoxReader::isEmpty);
         if (var3 == null) {
            this.step = Steps.TAKE_EMPTY_KIT;
         } else if (this.notInOperationRange(pos)) {
            this.gotoTarget(pos.getBtnPos(), 0, Steps.PLACE_EMPTY_KIT);
         } else {
            int var4 = this.getCurPlayerSlot();
            HeInvUtils.withItemInHand(var4, () -> HeBlockUtils.isContainer(pos.getKitPos()));
            this.delayNext(Steps.PUT_ITEM);
         }
      }
   }

   protected void placeKit(StoragePos pos, Predicate<ShulkerBoxReader> predicate) {
      BlockState var3 = this.mc.world.getBlockState(pos.getKitPos());
      if (var3.getBlock() instanceof ShulkerBoxBlock) {
         this.step = Steps.TAKE_ITEM;
      } else if (!var3.isAir()) {
         this.breakStep("<位置>被占用: " + Names.get(pos.getItem().getItem()));
      } else {
         ShulkerBoxReader var4 = this.findShulkerInPlayer(predicate);
         if (var4 == null) {
            this.step = Steps.TAKE_KIT;
         } else if (this.notInOperationRange(pos)) {
            this.gotoBtnPos(pos, "去拿kit", Steps.PLACE_KIT);
         } else {
            int var5 = this.getCurPlayerSlot();
            HeInvUtils.withItemInHand(var5, () -> HeBlockUtils.isContainer(pos.getKitPos()));
            this.delayNext(Steps.TAKE_ITEM);
         }
      }
   }

   protected void putKit(StoragePos pos, Predicate<ShulkerBoxReader> predicate) {
      if (this.notInOperationRange(pos)) {
         this.gotoBtnPos(pos, "<存kit>距离不够，尝试移动", Steps.PUT_KIT);
      } else {
         ShulkerBoxReader var3 = this.findShulkerInPlayer(predicate);
         if (var3 == null) {
            this.warning("放kit, 但身上没有...");
            this.step = Steps.NEXT;
         } else {
            this.openChest(pos.getPutPos(), var1 -> {
               if (this.isContainerFull()) {
                  this.error("<存kit>箱满，无法存放");
                  this.toggle();
               } else {
                  InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                  this.delayCloseNext(Steps.NEXT);
               }
            });
         }
      }
   }

   protected void takeKit(StoragePos var1, Predicate<ShulkerBoxReader> var2) {
      if (this.notInOperationRange(var1)) {
         this.gotoBtnPos(var1, "<拿kit>距离不够，尝试移动", Steps.TAKE_KIT);
      } else {
         this.openChest(var1.getTakePos(), var4 -> {
            ShulkerBoxReader var3 = this.findShulkerInScreen(var2);
            if (var3 == null) {
               this.error("库存不足");
               this.toggle();
            } else {
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.delayCloseNext(Steps.PLACE_KIT);
            }
         });
      }
   }

   protected void breakKit(StoragePos pos) {
      if (this.notInOperationRange(pos)) {
         this.gotoBtnPos(pos, "<挖盒子>距离不够, 尝试移动", Steps.BREAK_KIT);
      } else {
         BlockPos var2 = pos.getKitPos();
         BlockState var3 = this.mc.world.getBlockState(var2);
         if (!HeItemUtils.isShulkerBox(var3.getBlock().asItem())) {
            this.step = Steps.NEXT;
            this.setDelay(20);
         } else {
            this.swapToMainHand(var0 -> PICKAXES.contains(var0.getItem()));
            HeRotationUtils.rotate(var2, () -> BlockUtils.breakBlock(var2, true));
         }
      }
   }
}
