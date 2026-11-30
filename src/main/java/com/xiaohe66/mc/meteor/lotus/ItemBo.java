package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.component.type.OminousBottleAmplifierComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;

public class ItemBo {
   public static final ItemBo a = new ItemBo(Items.AIR);
   private final Item item;
   private final String c;
   private final RegistryKey<Enchantment> registryKey;
   private final PotionContentsComponent potionContentsComponent;
   private final Integer f;
   private final OminousBottleAmplifierComponent ominousBottleAmplifierComponent;

   public ItemBo(ItemStack stack) {
      this(stack, false);
   }

   public ItemBo(ItemStack item, boolean condition) {
      this.item = item.getItem();
      this.c = condition && item.getCustomName() != null ? item.getCustomName().getString() : null;
      this.registryKey = item.getItem() == Items.ENCHANTED_BOOK ? EnchantmentUtils.b(item) : null;
      PotionContentsComponent potionContentsComponent2 = (PotionContentsComponent)item.get(DataComponentTypes.POTION_CONTENTS);
      this.potionContentsComponent = potionContentsComponent2 != null && !potionContentsComponent2.equals(PotionContentsComponent.DEFAULT) ? potionContentsComponent2 : null;
      MapIdComponent mapIdComponent = (MapIdComponent)item.get(DataComponentTypes.MAP_ID);
      this.f = mapIdComponent != null ? mapIdComponent.id() : null;
      this.ominousBottleAmplifierComponent = a(item);
   }

   public static OminousBottleAmplifierComponent a(ItemStack stack) {
      return (OminousBottleAmplifierComponent)stack.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
   }

   @Deprecated
   public ItemBo(Item item) {
      this.item = item;
      this.c = null;
      this.registryKey = null;
      this.potionContentsComponent = null;
      this.f = null;
      this.ominousBottleAmplifierComponent = null;
   }

   public ItemBo(Item item, RegistryKey<Enchantment> registryKey) {
      this.item = item;
      this.c = null;
      this.registryKey = registryKey;
      this.potionContentsComponent = null;
      this.f = null;
      this.ominousBottleAmplifierComponent = null;
   }

   public Item a() {
      return this.item;
   }

   public RegistryKey<Enchantment> b() {
      return this.registryKey;
   }

   public PotionContentsComponent c() {
      return this.potionContentsComponent;
   }

   public Integer d() {
      return this.f;
   }

   public String e() {
      return this.item == Items.ENCHANTED_BOOK ? Names.get(this.registryKey) : Names.get(this.item);
   }

   public boolean b(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item item2 = stack.getItem();
         if (!Objects.equals(this.item, item2)) {
            return false;
         } else if (item2 == Items.ENCHANTED_BOOK) {
            RegistryKey registryKey2 = EnchantmentUtils.b(stack);
            return Objects.equals(this.registryKey, registryKey2);
         } else {
            PotionContentsComponent potionContentsComponent2 = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
            PotionContentsComponent potionContentsComponent3 = potionContentsComponent2 != null && !potionContentsComponent2.equals(PotionContentsComponent.DEFAULT) ? potionContentsComponent2 : null;
            if (!Objects.equals(this.potionContentsComponent, potionContentsComponent3)) {
               return false;
            } else {
               MapIdComponent mapIdComponent = (MapIdComponent)stack.get(DataComponentTypes.MAP_ID);
               Integer number = mapIdComponent != null ? mapIdComponent.id() : null;
               return !Objects.equals(this.f, number) ? false : Objects.equals(this.ominousBottleAmplifierComponent, a(stack));
            }
         }
      } else {
         return false;
      }
   }

   public int f() {
      return this.item.getMaxCount() * 27;
   }

   public static ItemBo a(Item item2) {
      return new ItemBo(item2);
   }

   @Override
   public boolean equals(Object other) {
      if (other != null && this.getClass() == other.getClass()) {
         ItemBo itemBo = (ItemBo)other;
         return Objects.equals(this.item, itemBo.item)
            && Objects.equals(this.c, itemBo.c)
            && Objects.equals(this.registryKey, itemBo.registryKey)
            && Objects.equals(this.potionContentsComponent, itemBo.potionContentsComponent)
            && Objects.equals(this.f, itemBo.f)
            && Objects.equals(this.ominousBottleAmplifierComponent, itemBo.ominousBottleAmplifierComponent);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int number = Objects.hashCode(this.item);
      number = 31 * number + Objects.hashCode(this.c);
      number = 31 * number + Objects.hashCode(this.registryKey);
      number = 31 * number + Objects.hashCode(this.potionContentsComponent);
      number = 31 * number + Objects.hashCode(this.f);
      return 31 * number + Objects.hashCode(this.ominousBottleAmplifierComponent);
   }
}
