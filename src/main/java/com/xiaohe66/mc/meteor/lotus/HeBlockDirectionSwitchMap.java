package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.Direction;

// $VF: synthetic class
class HeBlockDirectionSwitchMap {
   // $VF: synthetic field
   static final int[] numbers = new int[Direction.values().length];

   static {
      try {
         numbers[Direction.NORTH.ordinal()] = 1;
      } catch (NoSuchFieldError noSuchFieldError) {
      }

      try {
         numbers[Direction.WEST.ordinal()] = 2;
      } catch (NoSuchFieldError noSuchFieldError2) {
      }

      try {
         numbers[Direction.EAST.ordinal()] = 3;
      } catch (NoSuchFieldError noSuchFieldError3) {
      }
   }
}
