package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.block.entity.BlockEntity;

public class StorageEspLineEvent extends Event {
   private BlockEntity blockEntity;

   public StorageEspLineEvent(BlockEntity blockEntity) {
      super(EventPhase.a);
      this.blockEntity = blockEntity;
   }

   public BlockEntity a() {
      return this.blockEntity;
   }
}
