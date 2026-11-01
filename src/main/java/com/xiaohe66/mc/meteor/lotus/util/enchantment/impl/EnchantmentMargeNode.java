package com.xiaohe66.mc.meteor.lotus.util.enchantment.impl;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.EnchantmentNode;
import java.util.HashSet;
import java.util.Set;

public class EnchantmentMargeNode implements EnchantmentNode {
   private final EnchantmentNode left;
   private final EnchantmentNode right;
   private final int repairCost;
   private final int cost;
   private int costSum = -1;
   private Set<RegistryKey<Enchantment>> allEnchantmentKey;

   public EnchantmentMargeNode(EnchantmentNode left, EnchantmentNode right) {
      this.left = left;
      this.right = right;
      this.repairCost = Math.max(left.getRepairCost(), right.getRepairCost()) + 1;
      this.cost = left.getCost() + right.getCost();
   }

   @Override
   public int getRepairCost() {
      return this.repairCost;
   }

   @Override
   public int getCost() {
      return this.cost;
   }

   @Override
   public int getCostSum() {
      if (this.costSum < 0) {
         this.costSum = this.left.getRepairCost() + this.left.getCostSum() + this.right.getRepairCost() + this.right.getCostSum() + this.right.getCost();
      }

      return this.costSum;
   }

   public EnchantmentNode getLeft() {
      return this.left;
   }

   public EnchantmentNode getRight() {
      return this.right;
   }

   public Set<RegistryKey<Enchantment>> getAllEnchantmentKey() {
      if (this.allEnchantmentKey == null) {
         Set var1 = new HashSet();
         if (this.left instanceof EnchantmentMargeNode var2) {
            var1.addAll(var2.getAllEnchantmentKey());
         } else if (this.left instanceof EnchantmentBookNode var3) {
            var1.add(var3.getEnchantmentKey());
         }

         if (this.right instanceof EnchantmentMargeNode var5) {
            var1.addAll(var5.getAllEnchantmentKey());
         } else if (this.right instanceof EnchantmentBookNode var6) {
            var1.add(var6.getEnchantmentKey());
         }

         this.allEnchantmentKey = var1;
      }

      return this.allEnchantmentKey;
   }

   @Override
   public String toString() {
      StringBuilder var1 = new StringBuilder();
      if (this.left instanceof EnchantmentMargeNode) {
         var1.append('(')
            .append(this.left)
            .append('=')
            .append(this.left.getRepairCost())
            .append(',')
            .append(this.left.getCost())
            .append(',')
            .append(this.left.getCostSum())
            .append(')');
      } else {
         var1.append(this.left);
      }

      var1.append('+');
      if (this.right instanceof EnchantmentMargeNode) {
         var1.append('(')
            .append(this.right)
            .append('=')
            .append(this.right.getRepairCost())
            .append(',')
            .append(this.right.getCost())
            .append(',')
            .append(this.right.getCostSum())
            .append(')');
      } else {
         var1.append(this.right).append('(').append(this.right.getCost()).append(')');
      }

      return var1.toString();
   }
}
