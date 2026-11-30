package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.util.math.BlockPos;

public class DoublePos {
   private final BlockPos first;
   private final BlockPos second;

   public DoublePos(BlockPos blockPos, BlockPos blockPos2) {
      if (blockPos.compareTo(blockPos2) > 0) {
         this.first = blockPos2;
         this.second = blockPos;
      } else {
         this.first = blockPos;
         this.second = blockPos2;
      }
   }

   public BlockPos getFirst() {
      return this.first;
   }

   public BlockPos getSecond() {
      return this.second;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (other != null && this.getClass() == other.getClass()) {
         DoublePos doublePos = (DoublePos)other;
         return Objects.equals(this.first, doublePos.first) && Objects.equals(this.second, doublePos.second);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.first, this.second);
   }
}
