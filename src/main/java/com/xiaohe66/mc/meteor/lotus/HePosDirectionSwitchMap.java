package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.math.Direction;

// $VF: synthetic class
class HePosDirectionSwitchMap {
   // $VF: synthetic field
   static final int[] numbers = new int[Direction.values().length];

   static {
      try {
         numbers[Direction.NORTH.ordinal()] = 1;
      } catch (NoSuchFieldError noSuchFieldError) {
      }

      try {
         numbers[Direction.SOUTH.ordinal()] = 2;
      } catch (NoSuchFieldError noSuchFieldError2) {
      }

      try {
         numbers[Direction.WEST.ordinal()] = 3;
      } catch (NoSuchFieldError noSuchFieldError3) {
      }

      try {
         numbers[Direction.EAST.ordinal()] = 4;
      } catch (NoSuchFieldError noSuchFieldError4) {
      }
   }
}
