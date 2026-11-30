package com.xiaohe66.mc.meteor.lotus;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public class StorageItem {
   private static final Map<ItemBo, StorageItem> storageItemByItemBo = new HashMap<>();
   private static final Map<Set<ItemBo>, StorageItem> storageItemByItemBoSet = new HashMap<>();
   private final Set<ItemBo> itemBoSet;

   private StorageItem(Set<ItemBo> itemBoSet2) {
      this.itemBoSet = Set.copyOf(itemBoSet2);
   }

   public Item a() {
      return this.itemBoSet.stream().findFirst().map(ItemBo::a).orElse(Items.AIR);
   }

   public Set<ItemBo> b() {
      return this.itemBoSet;
   }

   public static StorageItem a(ItemBo itemBo) {
      return storageItemByItemBo.computeIfAbsent(itemBo, itemBo2 -> new StorageItem(Collections.singleton(itemBo)));
   }

   public static StorageItem a(Item item) {
      return a(new ItemBo(item));
   }

   public static StorageItem a(Item... items) {
      Set elements = Arrays.stream(items).map(ItemBo::new).collect(Collectors.toSet());
      return elements.size() == 1 ? a((ItemBo)elements.iterator().next()) : storageItemByItemBoSet.computeIfAbsent(elements, itemBoSet2 -> new StorageItem(elements));
   }

   public static StorageItem a(ItemBo... itemBoArray) {
      Set elements = Set.of(itemBoArray);
      return elements.size() == 1 ? a((ItemBo)elements.iterator().next()) : storageItemByItemBoSet.computeIfAbsent(elements, itemBoSet2 -> new StorageItem(elements));
   }

   @Override
   public boolean equals(Object other) {
      if (other != null && this.getClass() == other.getClass()) {
         StorageItem storageItem = (StorageItem)other;
         return this.itemBoSet.equals(storageItem.itemBoSet);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return this.itemBoSet.hashCode();
   }
}
