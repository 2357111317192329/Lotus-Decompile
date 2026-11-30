package com.xiaohe66.mc.meteor.lotus;

public enum AutoCraftingAmountMode {
   a,
   b,
   c;

   public int a() {
      return this.ordinal() + 1;
   }

   // $VF: synthetic method
   private static AutoCraftingAmountMode[] b() {
      return new AutoCraftingAmountMode[]{a, b, c};
   }
}
