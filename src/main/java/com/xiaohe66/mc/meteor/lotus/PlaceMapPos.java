package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.BlockPos;

public class PlaceMapPos {
   private final BlockPos blockPos;
   private String b;
   private boolean c;

   public PlaceMapPos(BlockPos blockPos) {
      this.blockPos = blockPos;
   }

   public PlaceMapPos(int number, int number2, int number3) {
      this.blockPos = new BlockPos(number, number2, number3);
   }

   public BlockPos a() {
      return this.blockPos;
   }

   public String b() {
      return this.b;
   }

   public void a(String text) {
      this.b = text;
   }

   public boolean c() {
      return this.c;
   }

   public void a(boolean condition) {
      this.c = condition;
   }
}
