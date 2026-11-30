package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.BlockPos;

public class StoragePos {
   private final StorageItem storageItem;
   private final BlockPos blockPos;
   private final BlockPos blockPos2;
   private final BlockPos blockPos3;
   private final BlockPos blockPos4;
   private final BlockPos blockPos5;

   public StoragePos(StorageItem storageItem, BlockPos blockPos, BlockPos blockPos2, BlockPos blockPos3, BlockPos blockPos4, BlockPos blockPos5) {
      this.storageItem = storageItem;
      this.blockPos = blockPos;
      this.blockPos2 = blockPos2;
      this.blockPos3 = blockPos3;
      this.blockPos4 = blockPos4;
      this.blockPos5 = blockPos5;
   }

   public StorageItem a() {
      return this.storageItem;
   }

   public BlockPos b() {
      return this.blockPos;
   }

   public BlockPos c() {
      return this.blockPos2;
   }

   public BlockPos d() {
      return this.blockPos3;
   }

   public BlockPos e() {
      return this.blockPos4;
   }

   public BlockPos f() {
      return this.blockPos5;
   }
}
