package com.xiaohe66.mc.meteor.lotus;

import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NumberNameComparator implements Comparator<String> {
   private static final Pattern NUMBER_PAIR_PATTERN = Pattern.compile("_(\\d+)_(\\d+)");
   public static final NumberNameComparator INSTANCE = new NumberNameComparator();

   private NumberNameComparator() {
   }

   public int compare(String text, String text2) {
      Matcher matcher = NUMBER_PAIR_PATTERN.matcher(text);
      String text3 = text;
      int number = 0;
      int number2 = 0;
      if (matcher.find()) {
         text3 = text.substring(0, matcher.start());
         number = Integer.parseInt(matcher.group(1));
         number2 = Integer.parseInt(matcher.group(2));
      }

      Matcher matcher2 = NUMBER_PAIR_PATTERN.matcher(text2);
      String text4 = text2;
      int number3 = 0;
      int number4 = 0;
      if (matcher2.find()) {
         text4 = text2.substring(0, matcher2.start());
         number3 = Integer.parseInt(matcher2.group(1));
         number4 = Integer.parseInt(matcher2.group(2));
      }

      int number5 = text3.compareTo(text4);
      if (number5 == 0) {
         number5 = Integer.compare(number, number3);
         if (number5 == 0) {
            number5 = Integer.compare(number2, number4);
         }
      }

      return number5;
   }
}
