package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.BlockPos;

public class BlockPosWarp {
   private final BlockPos blockPos;
   private final double b;

   public BlockPosWarp(BlockPos blockPos, double decimalValue) {
      this.blockPos = blockPos;
      this.b = decimalValue;
   }

   public BlockPos a() {
      return this.blockPos;
   }

   public double b() {
      return this.b;
   }
}
