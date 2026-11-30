package com.xiaohe66.mc.meteor.lotus;

import org.jetbrains.annotations.NotNull;

public interface EnchantmentNode extends Comparable<EnchantmentNode> {
   int a();

   int b();

   int c();

   default int compareTo(@NotNull EnchantmentNode enchantmentNode) {
      return Integer.compare(enchantmentNode.b(), this.b());
   }
}
