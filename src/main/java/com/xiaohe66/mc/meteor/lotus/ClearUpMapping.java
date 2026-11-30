package com.xiaohe66.mc.meteor.lotus;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class ClearUpMapping implements ISerializable<ClearUpMapping> {
   private Item item;
   private Set<Item> items;
   private boolean c;

   public ClearUpMapping(Item item, Collection<Item> items2, boolean condition) {
      this.item = item;
      this.items = new HashSet<>(items2);
      this.c = condition;
   }

   public ClearUpMapping() {
      this(Items.AIR, new HashSet<>(), true);
   }

   public Item a() {
      return this.item;
   }

   public void a(Item item) {
      this.item = item;
   }

   public Set<Item> b() {
      return this.items;
   }

   public void a(Collection<Item> items2) {
      this.items = new HashSet<>(items2);
   }

   public boolean c() {
      return this.c;
   }

   public void a(boolean condition) {
      this.c = condition;
   }

   public NbtCompound toTag() {
      NbtCompound nbtCompound = new NbtCompound();
      nbtCompound.putString("targetItem", Registries.ITEM.getId(this.item).toString());
      NbtList nbtList = new NbtList();

      for (Item item2 : this.items) {
         NbtCompound nbtCompound2 = new NbtCompound();
         nbtCompound2.putString("id", Registries.ITEM.getId(item2).toString());
         nbtList.add(nbtCompound2);
      }

      nbtCompound.put("relatedItems", nbtList);
      nbtCompound.putBoolean("enabled", this.c);
      return nbtCompound;
   }

   public ClearUpMapping a(NbtCompound nbtCompound) {
      Identifier identifier = Identifier.tryParse(nbtCompound.getString("targetItem", ""));
      this.item = identifier != null ? (Item)Registries.ITEM.get(identifier) : Items.AIR;
      this.items = new HashSet<>();

      for (NbtElement nbtElement : nbtCompound.getListOrEmpty("relatedItems")) {
         if (nbtElement.getType() == 10) {
            NbtCompound nbtCompound2 = (NbtCompound)nbtElement;
            Identifier identifier2 = Identifier.tryParse(nbtCompound2.getString("id", ""));
            if (identifier2 != null) {
               this.items.add((Item)Registries.ITEM.get(identifier2));
            }
         }
      }

      this.c = nbtCompound.getBoolean("enabled", true);
      return this;
   }

   @Override
   public ClearUpMapping fromTag(NbtCompound nbtCompound) {
      return this.a(nbtCompound);
   }
}
