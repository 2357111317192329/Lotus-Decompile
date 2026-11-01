package com.xiaohe66.mc.meteor.lotus.modules.printer;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.List;

public class PrinterBlockState extends BlockPosWarp {
   private List<BlockState> candidateStates;
   private BlockState targetState;
   private boolean requiresSneaking;
   private Direction clickDirection;

   public PrinterBlockState(BlockPos var1, double var2) {
      super(var1, var2);
   }

   public List<BlockState> getCandidateStates() {
      return this.candidateStates;
   }

   public void setCandidateStates(List<BlockState> var1) {
      this.candidateStates = var1;
   }

   public BlockState getTargetState() {
      return this.targetState;
   }

   public void setTargetState(BlockState var1) {
      this.targetState = var1;
   }

   public boolean requiresSneaking() {
      return this.requiresSneaking;
   }

   public void setRequiresSneaking(boolean var1) {
      this.requiresSneaking = var1;
   }

   public Direction getClickDirection() {
      return this.clickDirection;
   }

   public void setClickDirection(Direction var1) {
      this.clickDirection = var1;
   }
}
