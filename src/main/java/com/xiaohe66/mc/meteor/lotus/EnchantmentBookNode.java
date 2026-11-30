package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;

public class EnchantmentBookNode implements EnchantmentNode {
   private final RegistryKey<Enchantment> registryKey;
   private final int b;

   public EnchantmentBookNode(RegistryKey<Enchantment> registryKey) {
      this.registryKey = registryKey;
      this.b = EnchantmentUtils.c(registryKey);
   }

   @Override
   public int a() {
      return 0;
   }

   @Override
   public int b() {
      return this.b;
   }

   @Override
   public int c() {
      return 0;
   }

   public RegistryKey<Enchantment> d() {
      return this.registryKey;
   }

   public String e() {
      return Names.get(this.registryKey);
   }
}
