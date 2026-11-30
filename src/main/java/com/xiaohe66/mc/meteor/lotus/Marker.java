package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.BlockPos;

public class Marker {
   public double a;
   public double b;
   public double c;
   public boolean d;
   public int e;

   public Marker a(BlockPos blockPos, boolean condition, int number) {
      this.a = blockPos.getX();
      this.b = blockPos.getY();
      this.c = blockPos.getZ();
      this.d = condition;
      this.e = number;
      return this;
   }
}
