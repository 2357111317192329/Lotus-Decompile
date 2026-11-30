package com.xiaohe66.mc.meteor.lotus;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.registry.RegistryKey;

public enum AutoEnchantmentType {
   a(),
   b(Enchantments.EFFICIENCY, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.SILK_TOUCH),
   c(Enchantments.FORTUNE, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.EFFICIENCY),
   d(Enchantments.SWEEPING_EDGE, Enchantments.LOOTING, Enchantments.UNBREAKING, Enchantments.SHARPNESS, Enchantments.MENDING),
   e(
      Enchantments.SWEEPING_EDGE,
      Enchantments.LOOTING,
      Enchantments.SHARPNESS,
      Enchantments.FIRE_ASPECT,
      Enchantments.UNBREAKING,
      Enchantments.KNOCKBACK,
      Enchantments.MENDING
   ),
   f(Enchantments.RESPIRATION, Enchantments.PROTECTION, Enchantments.AQUA_AFFINITY, Enchantments.UNBREAKING, Enchantments.MENDING),
   g(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
   h(Enchantments.THORNS, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.PROTECTION),
   i(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
   j(Enchantments.BLAST_PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
   k(Enchantments.DEPTH_STRIDER, Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.FEATHER_FALLING, Enchantments.MENDING),
   l(Enchantments.BLAST_PROTECTION, Enchantments.DEPTH_STRIDER, Enchantments.UNBREAKING, Enchantments.FEATHER_FALLING, Enchantments.MENDING),
   m(Enchantments.UNBREAKING, Enchantments.MENDING),
   n(Enchantments.IMPALING, Enchantments.CHANNELING, Enchantments.LOYALTY, Enchantments.UNBREAKING, Enchantments.MENDING),
   o(Enchantments.POWER, Enchantments.INFINITY, Enchantments.UNBREAKING),
   p(
      Enchantments.LUNGE,
      Enchantments.LOOTING,
      Enchantments.SHARPNESS,
      Enchantments.FIRE_ASPECT,
      Enchantments.UNBREAKING,
      Enchantments.KNOCKBACK,
      Enchantments.MENDING
   );

   private final Set<RegistryKey<Enchantment>> registryKeySet;

   @SafeVarargs
   private AutoEnchantmentType(RegistryKey<Enchantment>... registryKey) {
      if (registryKey != null && registryKey.length > 0) {
         this.registryKeySet = Arrays.stream(registryKey).filter(Objects::nonNull).collect(Collectors.toSet());
      } else {
         this.registryKeySet = Collections.emptySet();
      }
   }

   public Set<RegistryKey<Enchantment>> a() {
      return this.registryKeySet;
   }

   // $VF: synthetic method
   private static AutoEnchantmentType[] b() {
      return new AutoEnchantmentType[]{a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, p};
   }
}
