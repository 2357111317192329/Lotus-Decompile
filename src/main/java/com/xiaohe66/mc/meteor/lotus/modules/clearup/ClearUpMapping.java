package com.xiaohe66.mc.meteor.lotus.modules.clearup;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.ISerializable;

public class ClearUpMapping implements ISerializable<ClearUpMapping> {
   private Item targetItem;
   private Set<Item> relatedItems;
   private boolean enabled;

   public ClearUpMapping(Item targetItem, Collection<Item> relatedItems, boolean enabled) {
      this.targetItem = targetItem;
      this.relatedItems = new HashSet<>(relatedItems);
      this.enabled = enabled;
   }

   public ClearUpMapping() {
      this(Items.AIR, new HashSet<>(), true);
   }

   public Item getTargetItem() {
      return this.targetItem;
   }

   public void setTargetItem(Item targetItem) {
      this.targetItem = targetItem;
   }

   public Set<Item> getRelatedItems() {
      return this.relatedItems;
   }

   public void setRelatedItems(Collection<Item> relatedItems) {
      this.relatedItems = new HashSet<>(relatedItems);
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   @Override
   public NbtCompound toTag() {
      NbtCompound var1 = new NbtCompound();
      var1.putString("targetItem", Registries.ITEM.getId(this.targetItem).toString());
      NbtList var2 = new NbtList();

      for (Item var4 : this.relatedItems) {
         NbtCompound var5 = new NbtCompound();
         var5.putString("id", Registries.ITEM.getId(var4).toString());
         var2.add(var5);
      }

      var1.put("relatedItems", var2);
      var1.putBoolean("enabled", this.enabled);
      return var1;
   }

   public ClearUpMapping fromTag(NbtCompound tag) {
      Identifier var2 = Identifier.tryParse(tag.getString("targetItem", ""));
      this.targetItem = var2 != null ? (Item)Registries.ITEM.get(var2) : Items.AIR;
      this.relatedItems = new HashSet<>();

      for (NbtElement var5 : tag.getListOrEmpty("relatedItems")) {
         if (var5.getType() == 10) {
            NbtCompound var6 = (NbtCompound)var5;
            Identifier var7 = Identifier.tryParse(var6.getString("id", ""));
            if (var7 != null) {
               this.relatedItems.add((Item)Registries.ITEM.get(var7));
            }
         }
      }

      this.enabled = tag.getBoolean("enabled", true);
      return this;
   }
}
