package com.xiaohe66.mc.meteor.lotus;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.item.Item;
import net.minecraft.util.math.Vec3d;

public class WarehouseHelper {
   private Set<Integer> numbers = Collections.emptySet();
   private Map<Item, ClearUpMapping> clearUpMappingByItem;
   private Map<ItemBo, StoragePos> storagePosByItemBo;
   private final Map<ItemBo, StoragePos> storagePosByItemBo2 = new HashMap<>();
   private final Map<Item, Item> itemByItem = new HashMap<>();
   private final Map<ItemBo, StoragePos> storagePosByItemBo3 = new HashMap<>();
   private final Map<Item, StoragePos> storagePosByItem = new HashMap<>();

   public void a(int number, Map<Item, ClearUpMapping> clearUpMappingByItem) {
      this.clearUpMappingByItem = clearUpMappingByItem;
      Map<ItemBo, StoragePos> storagePosByItemBo4 = HePosUtils.b(number, 4);
      this.storagePosByItemBo2.clear();

      for (Entry entry : storagePosByItemBo4.entrySet()) {
         ItemBo itemBo = (ItemBo)entry.getKey();
         if (HeItemUtils.a(itemBo.a())) {
            this.storagePosByItemBo2.put(itemBo, (StoragePos)entry.getValue());
         }
      }

      for (ItemBo itemBo2 : this.storagePosByItemBo2.keySet()) {
         storagePosByItemBo4.remove(itemBo2);
      }

      this.storagePosByItem.clear();
      this.itemByItem.clear();

      for (ClearUpMapping clearUpMapping : clearUpMappingByItem.values()) {
         if (clearUpMapping.c()) {
            StoragePos storagePos = (StoragePos)storagePosByItemBo4.get(ItemBo.a(clearUpMapping.a()));
            if (storagePos != null) {
               for (Item item : clearUpMapping.b()) {
                  this.storagePosByItem.put(item, storagePos);
                  this.itemByItem.put(item, clearUpMapping.a());
               }
            }
         }
      }

      this.storagePosByItemBo3.clear();

      for (Entry entry2 : storagePosByItemBo4.entrySet()) {
         ItemBo itemBo3 = (ItemBo)entry2.getKey();
         if (!clearUpMappingByItem.containsKey(itemBo3.a())) {
            this.storagePosByItemBo3.put(itemBo3, (StoragePos)entry2.getValue());
         }
      }

      this.storagePosByItemBo = storagePosByItemBo4;
      this.numbers = LotusUtils.c();
   }

   public ItemBo a(Set<ItemBo> itemBoSet) {
      Vec3d position = MeteorClient.mc.player.getEntityPos();
      double decimalValue = Double.MAX_VALUE;
      ItemBo itemBo = null;

      for (ItemBo itemBo2 : itemBoSet) {
         StoragePos storagePos = this.storagePosByItemBo3.get(itemBo2);
         if (storagePos != null) {
            double decimalValue2 = position.distanceTo(storagePos.f().toCenterPos());
            if (decimalValue2 < decimalValue) {
               decimalValue = decimalValue2;
               itemBo = itemBo2;
            }
         }
      }

      return itemBo;
   }

   public ItemBo b(Set<ItemBo> itemBoSet) {
      Vec3d position = MeteorClient.mc.player.getEntityPos();
      double decimalValue = Double.MAX_VALUE;
      ItemBo itemBo = null;

      for (ItemBo itemBo2 : itemBoSet) {
         StoragePos storagePos = this.storagePosByItem.get(itemBo2.a());
         if (storagePos != null) {
            double decimalValue2 = position.distanceTo(storagePos.f().toCenterPos());
            if (decimalValue2 < decimalValue) {
               decimalValue = decimalValue2;
               itemBo = itemBo2;
            }
         }
      }

      return itemBo;
   }

   public StoragePos a(ItemBo itemBo) {
      return this.storagePosByItemBo3.get(itemBo);
   }

   public StoragePos b(ItemBo itemBo) {
      return this.storagePosByItem.get(itemBo.a());
   }

   public Set<Item> a(Item item) {
      return this.clearUpMappingByItem.get(this.itemByItem.get(item)).b();
   }

   public boolean c(ItemBo itemBo) {
      return this.storagePosByItemBo3.containsKey(itemBo) || this.storagePosByItem.containsKey(itemBo.a());
   }

   public boolean a(int number) {
      return !this.numbers.contains(number);
   }

   public boolean a() {
      return this.storagePosByItemBo != null && !this.storagePosByItemBo.isEmpty();
   }

   public void b() {
      String text = this.storagePosByItemBo3.keySet().stream().map(ItemBo::e).collect(Collectors.joining(","));
      ChatUtils.info("成功识别到盒装物品: %s", new Object[]{text});
   }

   public Set<Integer> c() {
      return this.numbers;
   }

   public Map<Item, ClearUpMapping> d() {
      return this.clearUpMappingByItem;
   }

   public Map<ItemBo, StoragePos> e() {
      return this.storagePosByItemBo;
   }

   public Map<ItemBo, StoragePos> f() {
      return this.storagePosByItemBo2;
   }

   public Map<Item, Item> g() {
      return this.itemByItem;
   }

   public Map<ItemBo, StoragePos> h() {
      return this.storagePosByItemBo3;
   }

   public Map<Item, StoragePos> i() {
      return this.storagePosByItem;
   }

   public void j() {
      this.numbers.clear();
      this.clearUpMappingByItem = null;
      this.storagePosByItemBo = null;
      this.storagePosByItemBo2.clear();
      this.itemByItem.clear();
      this.storagePosByItemBo3.clear();
      this.storagePosByItem.clear();
   }
}
