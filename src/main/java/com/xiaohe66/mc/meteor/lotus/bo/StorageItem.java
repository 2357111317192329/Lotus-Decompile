package com.xiaohe66.mc.meteor.lotus.bo;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class StorageItem {
   private static final Map<ItemBo, StorageItem> itemCache = new HashMap<>();
   private static final Map<Set<ItemBo>, StorageItem> itemsCache = new HashMap<>();
   private final Set<ItemBo> items;

   private StorageItem(Set<ItemBo> items) {
      this.items = Set.copyOf(items);
   }

   public Item getItem() {
      return this.items.stream().findFirst().map(ItemBo::getItem).orElse(Items.AIR);
   }

   public Set<ItemBo> getItems() {
      return this.items;
   }

   public static StorageItem valueOf(ItemBo itemBo) {
      return itemCache.computeIfAbsent(itemBo, var1 -> new StorageItem(Collections.singleton(itemBo)));
   }

   public static StorageItem valueOf(Item var0) {
      return valueOf(new ItemBo(var0));
   }

   public static StorageItem valueOf(Item... var0) {
      Set var1 = Arrays.stream(var0).map(ItemBo::new).collect(Collectors.toSet());
      return var1.size() == 1 ? valueOf((ItemBo)var1.iterator().next()) : itemsCache.computeIfAbsent(var1, var1x -> new StorageItem(var1));
   }

   public static StorageItem valueOf(ItemBo... var0) {
      Set var1 = Set.of(var0);
      return var1.size() == 1 ? valueOf((ItemBo)var1.iterator().next()) : itemsCache.computeIfAbsent(var1, var1x -> new StorageItem(var1));
   }

   @Override
   public boolean equals(Object o) {
      if (o != null && this.getClass() == o.getClass()) {
         StorageItem var2 = (StorageItem)o;
         return this.items.equals(var2.items);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return this.items.hashCode();
   }
}
