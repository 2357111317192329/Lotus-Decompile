package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.EnchantmentNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentBookNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentEquipNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentMargeNode;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Map;

public class EnchantmentUtils {
   public static final MinecraftClient mc = MinecraftClient.getInstance();

   private EnchantmentUtils() {
   }

   public static Set<RegistryKey<Enchantment>> getEnchantment(ItemStack var0) {
      return getEnchantment(var0, false);
   }

   public static Set<RegistryKey<Enchantment>> getEnchantment(ItemStack itemStack, boolean isMaxLevel) {
      ItemEnchantmentsComponent var2 = EnchantmentHelper.getEnchantments(itemStack);
      if (var2.isEmpty()) {
         return Collections.emptySet();
      }

      Set var3 = new HashSet(var2.getSize());

      for (Entry var5 : var2.getEnchantmentEntries()) {
         RegistryEntry var6 = (RegistryEntry)var5.getKey();
         Optional var7 = var6.getKey();
         if (var7.isPresent() && (!isMaxLevel || var5.getIntValue() >= ((Enchantment)var6.value()).getMaxLevel())) {
            var3.add((RegistryKey)var7.get());
         }
      }

      return var3;
   }

   public static RegistryKey<Enchantment> getEnchantmentOne(ItemStack itemStack) {
      ItemEnchantmentsComponent var1 = EnchantmentHelper.getEnchantments(itemStack);

      for (Entry var3 : var1.getEnchantmentEntries()) {
         RegistryEntry var4 = (RegistryEntry)var3.getKey();
         Optional var5 = var4.getKey();
         if (var5.isPresent()) {
            RegistryKey var6 = (RegistryKey)var5.get();
            Enchantment var7 = (Enchantment)var4.value();
            if (var3.getIntValue() == var7.getMaxLevel()) {
               return var6;
            }
         }
      }

      return null;
   }

   public static boolean existAll(List<RegistryKey<Enchantment>> var0, ItemStack var1) {
      Set var2 = getEnchantment(var1);
      return existAll(var0, var2);
   }

   public static boolean existAll(List<RegistryKey<Enchantment>> needEnchantmentList, Set<RegistryKey<Enchantment>> checkSet) {
      for (RegistryKey var3 : needEnchantmentList) {
         if (!checkSet.contains(var3)) {
            return false;
         }
      }

      return true;
   }

   public static EnchantmentMargeNode bestStepSimple(ItemStack equipItemStack, Set<RegistryKey<Enchantment>> missEnchantmentSet) {
      EnchantmentNode var2 = bestStep(equipItemStack, missEnchantmentSet);

      while (var2 instanceof EnchantmentMargeNode) {
         EnchantmentMargeNode var3 = (EnchantmentMargeNode)var2;
         if (var3.getLeft() instanceof EnchantmentEquipNode var4) {
            return var3;
         }

         var2 = var3.getLeft();
      }

      throw new IllegalStateException("不应该运行到这里");
   }

   public static EnchantmentNode bestStep(ItemStack equipItemStack, Set<RegistryKey<Enchantment>> missEnchantmentSet) {
      EnchantmentEquipNode var2 = new EnchantmentEquipNode(equipItemStack);
      Set var3 = missEnchantmentSet.stream().map(EnchantmentBookNode::new).collect(Collectors.toSet());
      return bestStep(var2, var3);
   }

   public static EnchantmentNode bestStep(EnchantmentNode var0, Set<EnchantmentNode> var1) {
      return bestStep(var0, var1, false);
   }

   public static EnchantmentNode bestStep(EnchantmentNode var0, Set<EnchantmentNode> var1, boolean var2) {
      if (var1.isEmpty()) {
         return null;
      }

      List var3 = new LinkedList(var1);
      var3.sort(null);
      Map<Integer, List<EnchantmentNode>> var4 = new HashMap<>();
      var4.put(0, var3);
      int var5 = var3.size();
      EnchantmentNode var6 = var0;

      while (var5 > 0) {
         List var7 = var4.computeIfAbsent(var6.getRepairCost(), key -> new LinkedList());
         if (!var7.isEmpty()) {
            EnchantmentNode var16 = (EnchantmentNode)var7.removeFirst();
            var6 = new EnchantmentMargeNode(var6, var16);
            var5--;
            if (var2) {
               return var6;
            }
         } else {
            int var8 = 0;

            for (int var9 = 0; var9 < var6.getRepairCost(); var9++) {
               List var10 = var4.computeIfAbsent(var9, key -> new LinkedList());
               List var11 = var4.computeIfAbsent(var6.getRepairCost(), key -> new LinkedList());

               while (var10.size() >= 2) {
                  EnchantmentNode var12 = (EnchantmentNode)var10.removeFirst();
                  EnchantmentNode var13 = (EnchantmentNode)var10.removeLast();
                  EnchantmentMargeNode var14 = new EnchantmentMargeNode(var12, var13);
                  var8++;
                  var11.add(var14);
               }

               var11.sort(null);
            }

            if (var8 <= 0) {
               break;
            }

            var5 -= var8;
         }
      }

      int var15 = 0;
      EnchantmentNode var17 = null;

      while (var5 > 1 && var15 < 10) {
         List var18 = (List)var4.get(var15);

         while (!var18.isEmpty()) {
            if (var17 == null) {
               var17 = (EnchantmentNode)var18.removeLast();
            } else {
               EnchantmentNode var20 = (EnchantmentNode)var18.removeFirst();
               var17 = new EnchantmentMargeNode(var20, var17);
               var5--;
            }
         }

         var15++;
      }

      if (var5 > 0) {
         if (var17 == null) {
            for (java.util.Map.Entry var21 : var4.entrySet()) {
               if (!((List)var21.getValue()).isEmpty()) {
                  var17 = (EnchantmentNode)((List)var21.getValue()).removeFirst();
                  break;
               }
            }

            if (var17 == null) {
               throw new IllegalStateException("未知状态");
            }
         }

         var6 = new EnchantmentMargeNode(var6, var17);
      }

      return var6;
   }

   public static int getRepairCost(ItemStack itemStack) {
      return (Integer)itemStack.getOrDefault(DataComponentTypes.REPAIR_COST, 0);
   }

   public static int getAnvilCost(RegistryKey<Enchantment> registryKey) {
      return getEnchantmentInstance(registryKey).<Integer>map(Enchantment::getAnvilCost).orElseThrow();
   }

   public static int getMaxLevel(RegistryKey<Enchantment> registryKey) {
      return getEnchantmentInstance(registryKey).<Integer>map(Enchantment::getMaxLevel).orElseThrow();
   }

   public static int getCost(RegistryKey<Enchantment> registryKey) {
      Enchantment var1 = getEnchantmentInstance(registryKey).orElseThrow();
      return Math.max(1, var1.getAnvilCost() / 2) * var1.getMaxLevel();
   }

   public static int getCost(Set<RegistryKey<Enchantment>> var0) {
      int var1 = 0;

      for (RegistryKey var3 : var0) {
         var1 += getCost(var3);
      }

      return var1;
   }

   public static Optional<Enchantment> getEnchantmentInstance(RegistryKey<Enchantment> registryKey) {
      return mc.world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT).map(var1 -> (Enchantment)var1.get(registryKey));
   }

   public static int penaltyToWork(int penalty) {
      return penalty <= 0 ? 0 : 32 - Integer.numberOfLeadingZeros(penalty);
   }

   public static int workToPenalty(int work) {
      return work <= 0 ? 0 : (1 << work) - 1;
   }
}
