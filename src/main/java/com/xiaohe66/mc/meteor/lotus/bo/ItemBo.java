package com.xiaohe66.mc.meteor.lotus.bo;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import com.xiaohe66.mc.meteor.lotus.util.EnchantmentUtils;
import java.util.Objects;
import meteordevelopment.meteorclient.utils.misc.Names;

public class ItemBo {
   public static final ItemBo AIR = new ItemBo(Items.AIR);
   private final Item item;
   private final String name;
   private final RegistryKey<Enchantment> enchantment;
   private final PotionContentsComponent potionContents;
   private final Integer mapId;

   public ItemBo(ItemStack itemStack) {
      this(itemStack, false);
   }

   public ItemBo(ItemStack itemStack, boolean haveName) {
      this.item = itemStack.getItem();
      this.name = haveName && itemStack.getCustomName() != null ? itemStack.getCustomName().getString() : null;
      this.enchantment = itemStack.getItem() == Items.ENCHANTED_BOOK ? EnchantmentUtils.getEnchantmentOne(itemStack) : null;
      PotionContentsComponent var3 = (PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS);
      this.potionContents = var3 != null && !var3.equals(PotionContentsComponent.DEFAULT) ? var3 : null;
      MapIdComponent var4 = (MapIdComponent)itemStack.get(DataComponentTypes.MAP_ID);
      this.mapId = var4 != null ? var4.id() : null;
   }

   @Deprecated
   public ItemBo(Item item) {
      this.item = item;
      this.name = null;
      this.enchantment = null;
      this.potionContents = null;
      this.mapId = null;
   }

   public ItemBo(Item item, RegistryKey<Enchantment> enchantment) {
      this.item = item;
      this.name = null;
      this.enchantment = enchantment;
      this.potionContents = null;
      this.mapId = null;
   }

   public Item getItem() {
      return this.item;
   }

   public RegistryKey<Enchantment> getEnchantment() {
      return this.enchantment;
   }

   public PotionContentsComponent getPotionContents() {
      return this.potionContents;
   }

   public Integer getMapId() {
      return this.mapId;
   }

   public String getName() {
      return this.item == Items.ENCHANTED_BOOK ? Names.get(this.enchantment) : Names.get(this.item);
   }

   public boolean isSameItem(ItemStack itemStack) {
      if (itemStack != null && !itemStack.isEmpty()) {
         Item var2 = itemStack.getItem();
         if (!Objects.equals(this.item, var2)) {
            return false;
         }

         if (var2 == Items.ENCHANTED_BOOK) {
            RegistryKey var7 = EnchantmentUtils.getEnchantmentOne(itemStack);
            return Objects.equals(this.enchantment, var7);
         }

         PotionContentsComponent var3 = (PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS);
         PotionContentsComponent var4 = var3 != null && !var3.equals(PotionContentsComponent.DEFAULT) ? var3 : null;
         if (!Objects.equals(this.potionContents, var4)) {
            return false;
         }

         MapIdComponent var5 = (MapIdComponent)itemStack.get(DataComponentTypes.MAP_ID);
         Integer var6 = var5 != null ? var5.id() : null;
         return Objects.equals(this.mapId, var6);
      } else {
         return false;
      }
   }

   public int getMaxStackSize() {
      return this.item.getMaxCount() * 27;
   }

   public static ItemBo of(Item item) {
      return new ItemBo(item);
   }

   @Override
   public boolean equals(Object o) {
      if (o != null && this.getClass() == o.getClass()) {
         ItemBo var2 = (ItemBo)o;
         return Objects.equals(this.item, var2.item)
            && Objects.equals(this.name, var2.name)
            && Objects.equals(this.enchantment, var2.enchantment)
            && Objects.equals(this.potionContents, var2.potionContents)
            && Objects.equals(this.mapId, var2.mapId);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int var1 = Objects.hashCode(this.item);
      var1 = 31 * var1 + Objects.hashCode(this.name);
      var1 = 31 * var1 + Objects.hashCode(this.enchantment);
      var1 = 31 * var1 + Objects.hashCode(this.potionContents);
      return 31 * var1 + Objects.hashCode(this.mapId);
   }
}
