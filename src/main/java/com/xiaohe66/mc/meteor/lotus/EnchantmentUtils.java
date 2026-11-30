package com.xiaohe66.mc.meteor.lotus;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;

public class EnchantmentUtils {
   public static final MinecraftClient client = MinecraftClient.getInstance();

   private EnchantmentUtils() {
   }

   public static Set<RegistryKey<Enchantment>> a(ItemStack stack) {
      return a(stack, false);
   }

   public static Set<RegistryKey<Enchantment>> a(ItemStack stack, boolean condition) {
      ItemEnchantmentsComponent itemEnchantmentsComponent = EnchantmentHelper.getEnchantments(stack);
      if (itemEnchantmentsComponent.isEmpty()) {
         return Collections.emptySet();
      } else {
         HashSet elements = new HashSet(itemEnchantmentsComponent.getSize());

         for (Entry entry : itemEnchantmentsComponent.getEnchantmentEntries()) {
            RegistryEntry registryEntry = (RegistryEntry)entry.getKey();
            Optional key = registryEntry.getKey();
            if (key.isPresent() && (!condition || entry.getIntValue() >= ((Enchantment)registryEntry.value()).getMaxLevel())) {
               elements.add((RegistryKey)key.get());
            }
         }

         return elements;
      }
   }

   public static RegistryKey<Enchantment> b(ItemStack stack) {
      ItemEnchantmentsComponent itemEnchantmentsComponent = EnchantmentHelper.getEnchantments(stack);

      for (Entry entry : itemEnchantmentsComponent.getEnchantmentEntries()) {
         RegistryEntry registryEntry = (RegistryEntry)entry.getKey();
         Optional key = registryEntry.getKey();
         if (key.isPresent()) {
            RegistryKey registryKey = (RegistryKey)key.get();
            Enchantment enchantment = (Enchantment)registryEntry.value();
            if (entry.getIntValue() == enchantment.getMaxLevel()) {
               return registryKey;
            }
         }
      }

      return null;
   }

   public static boolean a(List<RegistryKey<Enchantment>> registryKeyList, ItemStack stack) {
      Set elements = a(stack);
      return a(registryKeyList, elements);
   }

   public static boolean a(List<RegistryKey<Enchantment>> registryKeyList, Set<RegistryKey<Enchantment>> registryKeySet) {
      for (RegistryKey registryKey : registryKeyList) {
         if (!registryKeySet.contains(registryKey)) {
            return false;
         }
      }

      return true;
   }

   public static EnchantmentMargeNode a(ItemStack stack, Set<RegistryKey<Enchantment>> registryKeySet) {
      EnchantmentNode enchantmentNode = b(stack, registryKeySet);

      while (enchantmentNode instanceof EnchantmentMargeNode) {
         EnchantmentMargeNode enchantmentMargeNode = (EnchantmentMargeNode)enchantmentNode;
         if (enchantmentMargeNode.d() instanceof EnchantmentEquipNode enchantmentEquipNode) {
            return enchantmentMargeNode;
         }

         enchantmentNode = enchantmentMargeNode.d();
      }

      throw new IllegalStateException("不应该运行到这里");
   }

   public static EnchantmentNode b(ItemStack stack, Set<RegistryKey<Enchantment>> registryKeySet) {
      EnchantmentEquipNode enchantmentEquipNode = new EnchantmentEquipNode(stack);
      Set elements = registryKeySet.stream().map(EnchantmentBookNode::new).collect(Collectors.toSet());
      return a(enchantmentEquipNode, elements);
   }

   public static EnchantmentNode a(EnchantmentNode enchantmentNode, Set<EnchantmentNode> enchantmentNodeSet) {
      return a(enchantmentNode, enchantmentNodeSet, false);
   }

   public static EnchantmentNode a(EnchantmentNode enchantmentNode, Set<EnchantmentNode> enchantmentNodeSet, boolean condition) {
      if (enchantmentNodeSet.isEmpty()) {
         return null;
      } else {
         LinkedList<EnchantmentNode> enchantmentNodeList = new LinkedList<>(enchantmentNodeSet);
         enchantmentNodeList.sort(null);
         HashMap<Integer, List<EnchantmentNode>> enchantmentNodeListByNumber = new HashMap<>();
         enchantmentNodeListByNumber.put(0, enchantmentNodeList);
         int size = enchantmentNodeList.size();
         Object value = enchantmentNode;

         while (size > 0) {
            List items = enchantmentNodeListByNumber.computeIfAbsent(((EnchantmentNode)value).a(), number -> new LinkedList());
            if (!items.isEmpty()) {
               EnchantmentNode enchantmentNode2 = (EnchantmentNode)items.removeFirst();
               value = new EnchantmentMargeNode((EnchantmentNode)value, enchantmentNode2);
               size--;
               if (condition) {
                  return (EnchantmentNode)value;
               }
            } else {
               int index = 0;

               for (int index2 = 0; index2 < ((EnchantmentNode)value).a(); index2++) {
                  List items2 = enchantmentNodeListByNumber.computeIfAbsent(index2, number2 -> new LinkedList());
                  List items3 = enchantmentNodeListByNumber.computeIfAbsent(((EnchantmentNode)value).a(), number3 -> new LinkedList());

                  while (items2.size() >= 2) {
                     EnchantmentNode enchantmentNode3 = (EnchantmentNode)items2.removeFirst();
                     EnchantmentNode enchantmentNode4 = (EnchantmentNode)items2.removeLast();
                     EnchantmentMargeNode enchantmentMargeNode = new EnchantmentMargeNode(enchantmentNode3, enchantmentNode4);
                     index++;
                     items3.add(enchantmentMargeNode);
                  }

                  items3.sort(null);
               }

               if (index <= 0) {
                  break;
               }

               size -= index;
            }
         }

         int index3 = 0;

         Object value2;
         for (value2 = null; size > 1 && index3 < 10; index3++) {
            List items4 = (List)enchantmentNodeListByNumber.get(index3);

            while (!items4.isEmpty()) {
               if (value2 == null) {
                  value2 = (EnchantmentNode)items4.removeLast();
               } else {
                  EnchantmentNode enchantmentNode5 = (EnchantmentNode)items4.removeFirst();
                  value2 = new EnchantmentMargeNode(enchantmentNode5, (EnchantmentNode)value2);
                  size--;
               }
            }
         }

         if (size > 0) {
            if (value2 == null) {
               for (java.util.Map.Entry entry : enchantmentNodeListByNumber.entrySet()) {
                  if (!((List)entry.getValue()).isEmpty()) {
                     value2 = (EnchantmentNode)((List)entry.getValue()).removeFirst();
                     break;
                  }
               }

               if (value2 == null) {
                  throw new IllegalStateException("未知状态");
               }
            }

            value = new EnchantmentMargeNode((EnchantmentNode)value, (EnchantmentNode)value2);
         }

         return (EnchantmentNode)value;
      }
   }

   public static int c(ItemStack stack) {
      return (Integer)stack.getOrDefault(DataComponentTypes.REPAIR_COST, 0);
   }

   public static int a(RegistryKey<Enchantment> registryKey) {
      return d(registryKey).<Integer>map(Enchantment::getAnvilCost).orElseThrow();
   }

   public static int b(RegistryKey<Enchantment> registryKey) {
      return d(registryKey).<Integer>map(Enchantment::getMaxLevel).orElseThrow();
   }

   public static int c(RegistryKey<Enchantment> registryKey) {
      Enchantment enchantment = d(registryKey).orElseThrow();
      return Math.max(1, enchantment.getAnvilCost() / 2) * enchantment.getMaxLevel();
   }

   public static int a(Set<RegistryKey<Enchantment>> registryKeySet) {
      int count = 0;

      for (RegistryKey registryKey : registryKeySet) {
         count += c(registryKey);
      }

      return count;
   }

   public static Optional<Enchantment> d(RegistryKey<Enchantment> registryKey) {
      return client.world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT).map(value -> (Enchantment)value.get(registryKey));
   }

   public static int a(int number) {
      return number <= 0 ? 0 : 32 - Integer.numberOfLeadingZeros(number);
   }

   public static int b(int number) {
      return number <= 0 ? 0 : (1 << number) - 1;
   }
}
