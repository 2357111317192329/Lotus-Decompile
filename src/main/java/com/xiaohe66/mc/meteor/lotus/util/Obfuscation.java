package com.xiaohe66.mc.meteor.lotus.util;

public final class Obfuscation {
   public Obfuscation() {
   }

   public static String xor(String text, int key) {
      char[] var2 = text.toCharArray();

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = (char)(var2[var3] ^ key);
      }

      return new String(var2);
   }
}
