package com.xiaohe66.mc.meteor.lotus.modules.printer;

import java.util.Comparator;
import java.util.List;


public enum PrinterSorter {
   远处 {
      @Override
      public void sort(List<PrinterBlockState> var1) {
         var1.sort((var0, var1x) -> Double.compare(var1x.getDistance(), var0.getDistance()));
      }
   },
   近处 {
      @Override
      public void sort(List<PrinterBlockState> var1) {
         var1.sort(Comparator.comparingDouble(BlockPosWarp::getDistance));
      }
   };

   PrinterSorter() {
   }

   public abstract void sort(List<PrinterBlockState> var1);
}
