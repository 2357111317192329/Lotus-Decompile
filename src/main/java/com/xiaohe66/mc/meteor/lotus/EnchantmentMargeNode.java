package com.xiaohe66.mc.meteor.lotus;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;

public class EnchantmentMargeNode implements EnchantmentNode {
   private final EnchantmentNode enchantmentNode;
   private final EnchantmentNode enchantmentNode2;
   private final int treeDepth;
   private final int d;
   private int cachedCost = -1;
   private Set<RegistryKey<Enchantment>> registryKeySet;

   public EnchantmentMargeNode(EnchantmentNode enchantmentNode, EnchantmentNode enchantmentNode2) {
      this.enchantmentNode = enchantmentNode;
      this.enchantmentNode2 = enchantmentNode2;
      this.treeDepth = Math.max(enchantmentNode.a(), enchantmentNode2.a()) + 1;
      this.d = enchantmentNode.b() + enchantmentNode2.b();
   }

   @Override
   public int a() {
      return this.treeDepth;
   }

   @Override
   public int b() {
      return this.d;
   }

   @Override
   public int c() {
      if (this.cachedCost < 0) {
         this.cachedCost = this.enchantmentNode.a() + this.enchantmentNode.c() + this.enchantmentNode2.a() + this.enchantmentNode2.c() + this.enchantmentNode2.b();
      }

      return this.cachedCost;
   }

   public EnchantmentNode d() {
      return this.enchantmentNode;
   }

   public EnchantmentNode e() {
      return this.enchantmentNode2;
   }

   public Set<RegistryKey<Enchantment>> f() {
      if (this.registryKeySet == null) {
         HashSet elements = new HashSet();
         if (this.enchantmentNode instanceof EnchantmentMargeNode enchantmentMargeNode) {
            elements.addAll(enchantmentMargeNode.f());
         } else if (this.enchantmentNode instanceof EnchantmentBookNode enchantmentBookNode) {
            elements.add(enchantmentBookNode.d());
         }

         if (this.enchantmentNode2 instanceof EnchantmentMargeNode enchantmentMargeNode2) {
            elements.addAll(enchantmentMargeNode2.f());
         } else if (this.enchantmentNode2 instanceof EnchantmentBookNode enchantmentBookNode2) {
            elements.add(enchantmentBookNode2.d());
         }

         this.registryKeySet = elements;
      }

      return this.registryKeySet;
   }

   public String g() {
      StringBuilder textBuilder = new StringBuilder();
      if (this.enchantmentNode instanceof EnchantmentMargeNode) {
         textBuilder.append('(').append(this.enchantmentNode).append('=').append(this.enchantmentNode.a()).append(',').append(this.enchantmentNode.b()).append(',').append(this.enchantmentNode.c()).append(')');
      } else {
         textBuilder.append(this.enchantmentNode);
      }

      textBuilder.append('+');
      if (this.enchantmentNode2 instanceof EnchantmentMargeNode) {
         textBuilder.append('(').append(this.enchantmentNode2).append('=').append(this.enchantmentNode2.a()).append(',').append(this.enchantmentNode2.b()).append(',').append(this.enchantmentNode2.c()).append(')');
      } else {
         textBuilder.append(this.enchantmentNode2).append('(').append(this.enchantmentNode2.b()).append(')');
      }

      return textBuilder.toString();
   }
}
