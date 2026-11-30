package com.xiaohe66.mc.meteor.lotus;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class StorageWarp {
   private final ItemStack[] stacks;
   private final ShulkerBoxReader[] shulkerBoxReaderArray;
   private final Set<ItemBo> itemBoSet = new HashSet<>();
   private Map<ItemBo, Integer> numberByItemBo;
   private Map<Item, Map<ItemBo, ItemStack>> stackByItemBoByItem;
   private ItemBo itemBo;
   private ItemStack stack;

   public StorageWarp(ItemStack[] stacks) {
      this.stacks = stacks;
      this.shulkerBoxReaderArray = new ShulkerBoxReader[stacks.length];
   }

   public ItemStack a(int number) {
      return this.stacks[number];
   }

   public int a() {
      return this.stacks.length;
   }

   public ItemStack b() {
      if (this.stack != null) {
         return this.stack;
      } else {
         ItemBo itemBo2 = this.c();
         ItemStack stack2 = ItemStack.EMPTY;
         Item item = itemBo2.a();
         if (HeItemUtils.a(item)) {
            this.d();
            Map<ItemBo, ItemStack> stackByItemBo = this.stackByItemBoByItem.get(item);
            double decimalValue = 0.0;
            Entry entry = null;

            for (Entry entry2 : stackByItemBo.entrySet()) {
               double maxCount = ((ItemStack)entry2.getValue()).getCount() * 1.0 / ((ItemBo)entry2.getKey()).a().getMaxCount();
               if (maxCount > decimalValue) {
                  decimalValue = maxCount;
                  entry = entry2;
               }
            }

            if (entry != null) {
               stack2 = (ItemStack)entry.getValue();
            }
         } else {
            for (ItemStack stack3 : this.stacks) {
               if (!stack3.isEmpty()) {
                  ItemBo itemBo3 = new ItemBo(stack3);
                  if (itemBo2.equals(itemBo3)) {
                     if (stack2.isEmpty()) {
                        stack2 = stack3.copy();
                     } else {
                        stack2.setCount(stack2.getCount() + stack3.getCount());
                     }
                  }
               }
            }
         }

         this.stack = stack2;
         return this.stack;
      }
   }

   public boolean a(ItemBo itemBo2) {
      this.e();
      this.d();
      return this.itemBoSet.contains(itemBo2);
   }

   public ItemBo c() {
      if (this.itemBo == null) {
         this.e();
         if (this.numberByItemBo.isEmpty()) {
            return null;
         }

         double decimalValue = 0.0;
         Entry entry = null;

         for (Entry entry2 : this.numberByItemBo.entrySet()) {
            double maxCount = ((Integer)entry2.getValue()).doubleValue() / ((ItemBo)entry2.getKey()).a().getMaxCount();
            if (maxCount > decimalValue) {
               decimalValue = maxCount;
               entry = entry2;
            }
         }

         this.itemBo = entry == null ? null : (ItemBo)entry.getKey();
      }

      return this.itemBo;
   }

   private void d() {
      if (this.stackByItemBoByItem == null) {
         this.stackByItemBoByItem = new HashMap<>();

         for (int index = 0; index < this.stacks.length; index++) {
            ItemStack stack2 = this.stacks[index];
            Item item = stack2.getItem();
            if (HeItemUtils.a(item)) {
               Map lookup = this.stackByItemBoByItem.computeIfAbsent(item, value -> new HashMap<>());
               if (this.shulkerBoxReaderArray[index] == null) {
                  this.shulkerBoxReaderArray[index] = new ShulkerBoxReader(stack2);
               }

               ShulkerBoxReader shulkerBoxReader = this.shulkerBoxReaderArray[index];

               for (ItemStack stack3 : shulkerBoxReader.h()) {
                  ItemBo itemBo2 = new ItemBo(stack3);
                  if (lookup.containsKey(itemBo2)) {
                     ItemStack stack4 = (ItemStack)lookup.get(itemBo2);
                     stack4.setCount(stack4.getCount() + stack3.getCount());
                  } else {
                     lookup.put(itemBo2, stack3.copy());
                     this.itemBoSet.add(itemBo2);
                  }
               }
            }
         }
      }
   }

   private void e() {
      if (this.numberByItemBo == null) {
         this.numberByItemBo = new LinkedHashMap<>();

         for (ItemStack stack2 : this.stacks) {
            if (!stack2.isEmpty()) {
               ItemBo itemBo2 = new ItemBo(stack2);
               this.numberByItemBo.merge(itemBo2, stack2.getCount(), Integer::sum);
               this.itemBoSet.add(itemBo2);
            }
         }
      }
   }
}
