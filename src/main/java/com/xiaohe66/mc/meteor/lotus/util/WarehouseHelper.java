package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.item.Item;
import net.minecraft.util.math.Vec3d;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.clearup.ClearUpMapping;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class WarehouseHelper {
   private Set<Integer> lockedSlots = Collections.emptySet();
   private Map<Item, ClearUpMapping> mappings;
   private Map<ItemBo, StoragePos> allPositions;
   private final Map<ItemBo, StoragePos> mappedPositions = new HashMap<>();
   private final Map<Item, Item> mappingItems = new HashMap<>();
   private final Map<ItemBo, StoragePos> unmappedPositions = new HashMap<>();
   private final Map<Item, StoragePos> mappedItemPositions = new HashMap<>();

   public WarehouseHelper() {
   }

   public void init(int range, Map<Item, ClearUpMapping> mappings) {
      this.mappings = mappings;
      Map<ItemBo, StoragePos> var3 = HePosUtils.scanFrames(range, 4);
      this.mappedPositions.clear();

      for (Entry var5 : var3.entrySet()) {
         ItemBo var6 = (ItemBo)var5.getKey();
         if (HeItemUtils.isShulkerBox(var6.getItem())) {
            this.mappedPositions.put(var6, (StoragePos)var5.getValue());
         }
      }

      for (ItemBo var12 : this.mappedPositions.keySet()) {
         var3.remove(var12);
      }

      this.mappedItemPositions.clear();
      this.mappingItems.clear();

      for (ClearUpMapping var13 : mappings.values()) {
         if (var13.isEnabled()) {
            StoragePos var15 = (StoragePos)var3.get(ItemBo.of(var13.getTargetItem()));
            if (var15 != null) {
               for (Item var8 : var13.getRelatedItems()) {
                  this.mappedItemPositions.put(var8, var15);
                  this.mappingItems.put(var8, var13.getTargetItem());
               }
            }
         }
      }

      this.unmappedPositions.clear();

      for (Entry var14 : var3.entrySet()) {
         ItemBo var16 = (ItemBo)var14.getKey();
         if (!mappings.containsKey(var16.getItem())) {
            this.unmappedPositions.put(var16, (StoragePos)var14.getValue());
         }
      }

      this.allPositions = var3;
      this.lockedSlots = LotusUtils.getLockedSlots();
   }

   public ItemBo findNearestUnmapped(Set<ItemBo> itemBos) {
      Vec3d var2 = MeteorClient.mc.player.getEntityPos();
      double var3 = 1.7976931348623157E308;
      ItemBo var5 = null;

      for (ItemBo var7 : itemBos) {
         StoragePos var8 = this.unmappedPositions.get(var7);
         if (var8 != null) {
            double var9 = var2.distanceTo(var8.getBtnPos().toCenterPos());
            if (var9 < var3) {
               var3 = var9;
               var5 = var7;
            }
         }
      }

      return var5;
   }

   public ItemBo findNearestMapped(Set<ItemBo> itemBos) {
      Vec3d var2 = MeteorClient.mc.player.getEntityPos();
      double var3 = 1.7976931348623157E308;
      ItemBo var5 = null;

      for (ItemBo var7 : itemBos) {
         StoragePos var8 = this.mappedItemPositions.get(var7.getItem());
         if (var8 != null) {
            double var9 = var2.distanceTo(var8.getBtnPos().toCenterPos());
            if (var9 < var3) {
               var3 = var9;
               var5 = var7;
            }
         }
      }

      return var5;
   }

   public StoragePos getUnmappedPosition(ItemBo itemBo) {
      return this.unmappedPositions.get(itemBo);
   }

   public StoragePos getMappedPosition(ItemBo itemBo) {
      return this.mappedItemPositions.get(itemBo.getItem());
   }

   public Set<Item> getRelatedItems(Item item) {
      return this.mappings.get(this.mappingItems.get(item)).getRelatedItems();
   }

   public boolean isMapped(ItemBo itemBo) {
      return this.unmappedPositions.containsKey(itemBo) || this.mappedItemPositions.containsKey(itemBo.getItem());
   }

   public boolean isUnlockedSlot(int slot) {
      return !this.lockedSlots.contains(slot);
   }

   public boolean hasConfig() {
      return this.allPositions != null && !this.allPositions.isEmpty();
   }

   public void printIdentified() {
      String var1 = this.unmappedPositions.keySet().stream().map(ItemBo::getName).collect(Collectors.joining(","));
      ChatUtils.info("成功识别到盒装物品: %s", var1);
   }

   public Set<Integer> getLockedSlots() {
      return this.lockedSlots;
   }

   public Map<Item, ClearUpMapping> getMappings() {
      return this.mappings;
   }

   public Map<ItemBo, StoragePos> getAllPositions() {
      return this.allPositions;
   }

   public Map<ItemBo, StoragePos> getMappedPositions() {
      return this.mappedPositions;
   }

   public Map<Item, Item> getMappingItems() {
      return this.mappingItems;
   }

   public Map<ItemBo, StoragePos> getUnmappedPositions() {
      return this.unmappedPositions;
   }

   public Map<Item, StoragePos> getMappedItemPositions() {
      return this.mappedItemPositions;
   }

   public void clear() {
      this.lockedSlots.clear();
      this.mappings = null;
      this.allPositions = null;
      this.mappedPositions.clear();
      this.mappingItems.clear();
      this.unmappedPositions.clear();
      this.mappedItemPositions.clear();
   }
}
