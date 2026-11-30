package com.xiaohe66.mc.meteor.lotus;

import java.util.Set;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public class WarehouseModule extends WalkModule {
   public static final Set<Item> items2 = Set.of(Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);

   public WarehouseModule(String moduleName, String moduleDescription) {
      super(moduleName, moduleDescription);
   }

   protected void b(StoragePos storagePos6) {
      ShulkerBoxReader shulkerBoxReader = this.c(ShulkerBoxReader::a);
      if (shulkerBoxReader == null) {
         this.a(Steps.NEXT);
      } else if (this.a(storagePos6)) {
         this.a(storagePos6, "<存kit>距离不够，尝试移动", Steps.PUT_EMPTY_KIT);
      } else {
         this.a(storagePos6.c(), value -> {
            if (this.q()) {
               this.a("<存kit>箱满，无法存放");
            } else {
               InvUtils.shiftClick().slot(this.t());
               this.b(Steps.NEXT);
            }
         });
      }
   }

   protected void a(StoragePos storagePos6, int number) {
      int index = 0;

      for (int index2 = 0; index2 < 36; index2++) {
         ItemStack stack = this.a(index2);
         if (HeItemUtils.a(stack.getItem())) {
            ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);
            if (shulkerBoxReader.a()) {
               index++;
            }
         }
      }

      if (index >= number) {
         this.a(Steps.PLACE_EMPTY_KIT);
      } else if (this.a(storagePos6)) {
         this.a(storagePos6, "<拿空盒>距离不够，尝试移动", Steps.TAKE_EMPTY_KIT);
      } else {
         this.a(storagePos6.d(), value -> {
            ShulkerBoxReader shulkerBoxReader2 = this.e(ShulkerBoxReader::a);
            if (shulkerBoxReader2 != null) {
               InvUtils.shiftClick().slotId(this.v());
               this.l();
            } else {
               this.error("<空盒箱>缺少空盒子", new Object[0]);
               this.toggle();
            }
         });
      }
   }

   protected void c(StoragePos storagePos6) {
      BlockState blockState = this.mc.world.getBlockState(storagePos6.e());
      if (blockState.getBlock() instanceof ShulkerBoxBlock) {
         this.currentStep = Steps.PUT_ITEM;
      } else if (!blockState.isAir()) {
         this.a("<位置>被占用: " + Names.get(storagePos6.a().a()));
      } else {
         ShulkerBoxReader shulkerBoxReader = this.c(ShulkerBoxReader::a);
         if (shulkerBoxReader == null) {
            this.currentStep = Steps.TAKE_EMPTY_KIT;
         } else if (this.a(storagePos6)) {
            this.a(storagePos6.f(), 0, Steps.PLACE_EMPTY_KIT);
         } else {
            int number = this.t();
            HeInvUtils.a(number, () -> HeBlockUtils.d(storagePos6.e()));
            this.c(Steps.PUT_ITEM);
         }
      }
   }

   protected void a(StoragePos storagePos6, Predicate<ShulkerBoxReader> predicate) {
      BlockState blockState = this.mc.world.getBlockState(storagePos6.e());
      if (blockState.getBlock() instanceof ShulkerBoxBlock) {
         this.currentStep = Steps.TAKE_ITEM;
      } else if (!blockState.isAir()) {
         this.a("<位置>被占用: " + Names.get(storagePos6.a().a()));
      } else {
         ShulkerBoxReader shulkerBoxReader = this.c(predicate);
         if (shulkerBoxReader == null) {
            this.currentStep = Steps.TAKE_KIT;
         } else if (this.a(storagePos6)) {
            this.a(storagePos6, "去拿kit", Steps.PLACE_KIT);
         } else {
            int number = this.t();
            HeInvUtils.a(number, () -> HeBlockUtils.d(storagePos6.e()));
            this.c(Steps.TAKE_ITEM);
         }
      }
   }

   protected void b(StoragePos storagePos6, Predicate<ShulkerBoxReader> predicate) {
      if (this.a(storagePos6)) {
         this.a(storagePos6, "<存kit>距离不够，尝试移动", this.currentStep);
      } else {
         ShulkerBoxReader shulkerBoxReader = this.c(predicate);
         if (shulkerBoxReader == null) {
            this.warning("放kit, 但身上没有...", new Object[0]);
            this.currentStep = Steps.NEXT;
         } else {
            this.a(storagePos6.c(), value -> {
               if (this.q()) {
                  this.error("<存kit>箱满，无法存放", new Object[0]);
                  this.toggle();
               } else {
                  InvUtils.shiftClick().slot(this.t());
                  this.b(Steps.NEXT);
               }
            });
         }
      }
   }

   protected void c(StoragePos storagePos6, Predicate<ShulkerBoxReader> predicate) {
      if (this.a(storagePos6)) {
         this.a(storagePos6, "<拿kit>距离不够，尝试移动", Steps.TAKE_KIT);
      } else {
         this.a(storagePos6.d(), value -> {
            ShulkerBoxReader shulkerBoxReader = this.e(predicate);
            if (shulkerBoxReader == null) {
               this.error("库存不足", new Object[0]);
               this.toggle();
            } else {
               InvUtils.shiftClick().slotId(this.v());
               this.b(Steps.PLACE_KIT);
            }
         });
      }
   }

   protected void d(StoragePos storagePos6) {
      if (this.a(storagePos6)) {
         this.a(storagePos6, "<挖盒子>距离不够, 尝试移动", Steps.BREAK_KIT);
      } else {
         BlockPos blockPos = storagePos6.e();
         BlockState blockState = this.mc.world.getBlockState(blockPos);
         if (!HeItemUtils.a(blockState.getBlock().asItem())) {
            this.currentStep = Steps.NEXT;
            this.c(20);
         } else {
            this.f(value -> items2.contains(value.getItem()));
            HeRotationUtils.a(blockPos, (Runnable)(() -> BlockUtils.breakBlock(blockPos, true)));
         }
      }
   }
}
