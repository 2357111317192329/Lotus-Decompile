package com.xiaohe66.mc.meteor.lotus.bo;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public class StorageWarp {
   private final ItemStack[] stacks;
   private final ShulkerBoxReader[] readers;
   private final Set<ItemBo> items = new HashSet<>();
   private Map<ItemBo, Integer> itemCounts;
   private Map<Item, Map<ItemBo, ItemStack>> shulkerStacks;
   private ItemBo bestItem;
   private ItemStack cachedStack;

   public StorageWarp(ItemStack[] stacks) {
      this.stacks = stacks;
      this.readers = new ShulkerBoxReader[stacks.length];
   }

   public ItemStack getStack(int index) {
      return this.stacks[index];
   }

   public int getSize() {
      return this.stacks.length;
   }

   public ItemStack getStack() {
      if (this.cachedStack != null) {
         return this.cachedStack;
      }

      ItemBo var1 = this.getBestItem();
      ItemStack var2 = ItemStack.EMPTY;
      Item var3 = var1.getItem();
      if (HeItemUtils.isShulkerBox(var3)) {
         this.initShulkerBoxes();
         Map<ItemBo, ItemStack> var4 = this.shulkerStacks.get(var3);
         double var5 = 0.0;
         Entry var7 = null;

         for (Entry var9 : var4.entrySet()) {
            double var10 = ((ItemStack)var9.getValue()).getCount() * 1.0 / ((ItemBo)var9.getKey()).getItem().getMaxCount();
            if (var10 > var5) {
               var5 = var10;
               var7 = var9;
            }
         }

         if (var7 != null) {
            var2 = (ItemStack)var7.getValue();
         }
      } else {
         for (ItemStack var14 : this.stacks) {
            if (!var14.isEmpty()) {
               ItemBo var15 = new ItemBo(var14);
               if (var1.equals(var15)) {
                  if (var2.isEmpty()) {
                     var2 = var14.copy();
                  } else {
                     var2.setCount(var2.getCount() + var14.getCount());
                  }
               }
            }
         }
      }

      this.cachedStack = var2;
      return this.cachedStack;
   }

   public boolean contains(ItemBo itemBo) {
      this.initItemCounts();
      this.initShulkerBoxes();
      return this.items.contains(itemBo);
   }

   public ItemBo getBestItem() {
      if (this.bestItem == null) {
         this.initItemCounts();
         if (this.itemCounts.isEmpty()) {
            return null;
         }

         double var1 = 0.0;
         Entry var3 = null;

         for (Entry var5 : this.itemCounts.entrySet()) {
            double var6 = ((Integer)var5.getValue()).doubleValue() / ((ItemBo)var5.getKey()).getItem().getMaxCount();
            if (var6 > var1) {
               var1 = var6;
               var3 = var5;
            }
         }

         this.bestItem = var3 == null ? null : (ItemBo)var3.getKey();
      }

      return this.bestItem;
   }

   private void initShulkerBoxes() {
      if (this.shulkerStacks == null) {
         this.shulkerStacks = new HashMap<>();

         for (int var1 = 0; var1 < this.stacks.length; var1++) {
            ItemStack var2 = this.stacks[var1];
            Item var3 = var2.getItem();
            if (HeItemUtils.isShulkerBox(var3)) {
               Map var4 = this.shulkerStacks.computeIfAbsent(var3, var0 -> new HashMap<>());
               if (this.readers[var1] == null) {
                  this.readers[var1] = new ShulkerBoxReader(var2);
               }

               ShulkerBoxReader var5 = this.readers[var1];

               for (ItemStack var7 : var5.getCondensed()) {
                  ItemBo var8 = new ItemBo(var7);
                  if (var4.containsKey(var8)) {
                     ItemStack var9 = (ItemStack)var4.get(var8);
                     var9.setCount(var9.getCount() + var7.getCount());
                  } else {
                     var4.put(var8, var7.copy());
                     this.items.add(var8);
                  }
               }
            }
         }
      }
   }

   private void initItemCounts() {
      if (this.itemCounts == null) {
         this.itemCounts = new LinkedHashMap<>();

         for (ItemStack var4 : this.stacks) {
            if (!var4.isEmpty()) {
               ItemBo var5 = new ItemBo(var4);
               this.itemCounts.merge(var5, var4.getCount(), Integer::sum);
               this.items.add(var5);
            }
         }
      }
   }
}
