package com.xiaohe66.mc.meteor.lotus;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class PrinterBlockState extends BlockPosWarp {
   private List<BlockState> blockStates;
   private BlockState blockState;
   private boolean c;
   private Direction direction;

   public PrinterBlockState(BlockPos blockPos2, double decimalValue) {
      super(blockPos2, decimalValue);
   }

   public List<BlockState> c() {
      return this.blockStates;
   }

   public void a(List<BlockState> blockStates) {
      this.blockStates = blockStates;
   }

   public BlockState d() {
      return this.blockState;
   }

   public void a(BlockState blockState) {
      this.blockState = blockState;
   }

   public boolean e() {
      return this.c;
   }

   public void a(boolean condition) {
      this.c = condition;
   }

   public Direction f() {
      return this.direction;
   }

   public void a(Direction direction) {
      this.direction = direction;
   }
}
