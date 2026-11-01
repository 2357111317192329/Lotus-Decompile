package com.xiaohe66.mc.meteor.lotus.util;

import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class NumberNameComparator implements Comparator<String> {
   private static final Pattern PATTERN = Pattern.compile("_(\\d+)_(\\d+)");
   public static final NumberNameComparator INSTANCE = new NumberNameComparator();

   private NumberNameComparator() {
   }

   public int compare(String name1, String name2) {
      Matcher var3 = PATTERN.matcher(name1);
      String var4 = name1;
      int var5 = 0;
      int var6 = 0;
      if (var3.find()) {
         var4 = name1.substring(0, var3.start());
         var5 = Integer.parseInt(var3.group(1));
         var6 = Integer.parseInt(var3.group(2));
      }

      Matcher var7 = PATTERN.matcher(name2);
      String var8 = name2;
      int var9 = 0;
      int var10 = 0;
      if (var7.find()) {
         var8 = name2.substring(0, var7.start());
         var9 = Integer.parseInt(var7.group(1));
         var10 = Integer.parseInt(var7.group(2));
      }

      int var11 = var4.compareTo(var8);
      if (var11 == 0) {
         var11 = Integer.compare(var5, var9);
         if (var11 == 0) {
            var11 = Integer.compare(var6, var10);
         }
      }

      return var11;
   }
}
