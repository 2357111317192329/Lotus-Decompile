package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.block.entity.BlockEntity;

public class StorageFinderEvent extends Event {
   private static final StorageFinderEvent a = new StorageFinderEvent();
   private BlockEntity blockEntity;

   private StorageFinderEvent() {
      super(EventPhase.b);
   }

   public static StorageFinderEvent a(BlockEntity blockEntity2) {
      a.blockEntity = blockEntity2;
      a.a(false);
      return a;
   }

   public BlockEntity a() {
      return this.blockEntity;
   }
}
