package com.xiaohe66.mc.meteor.lotus.bo;

import com.xiaohe66.mc.meteor.lotus.util.EnchantmentUtils;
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
    public static final ItemBo AIR = new ItemBo(Items.AIR);
    private final Item item;
    private final String name;
    private final RegistryKey<Enchantment> enchantment;
    private final PotionContentsComponent potionContents;
    private final Integer mapId;
    private final OminousBottleAmplifierComponent ominousBottleAmplifier;

    public ItemBo(ItemStack stack) {
        this(stack, false);
    }

    public ItemBo(ItemStack stack, boolean haveName) {
        this.item = stack.getItem();
        this.name = haveName && stack.getCustomName() != null ? stack.getCustomName().getString() : null;
        this.enchantment = stack.getItem() == Items.ENCHANTED_BOOK ? EnchantmentUtils.getEnchantmentOne(stack) : null;
        PotionContentsComponent potion = stack.get(DataComponentTypes.POTION_CONTENTS);
        this.potionContents = potion != null && !potion.equals(PotionContentsComponent.DEFAULT) ? potion : null;
        MapIdComponent mapIdComponent = stack.get(DataComponentTypes.MAP_ID);
        this.mapId = mapIdComponent != null ? mapIdComponent.id() : null;
        this.ominousBottleAmplifier = getOminousBottleAmplifier(stack);
    }

    @Deprecated
    public ItemBo(Item item) {
        this.item = item;
        this.name = null;
        this.enchantment = null;
        this.potionContents = null;
        this.mapId = null;
        this.ominousBottleAmplifier = null;
    }

    public ItemBo(Item item, RegistryKey<Enchantment> enchantment) {
        this.item = item;
        this.name = null;
        this.enchantment = enchantment;
        this.potionContents = null;
        this.mapId = null;
        this.ominousBottleAmplifier = null;
    }

    public static ItemBo of(Item item) {
        return new ItemBo(item);
    }

    public static OminousBottleAmplifierComponent getOminousBottleAmplifier(ItemStack stack) {
        return stack.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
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

    public boolean isSameItem(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            Item testItem = stack.getItem();
            if (!Objects.equals(this.item, testItem)) {
                return false;
            } else if (testItem == Items.ENCHANTED_BOOK) {
                RegistryKey<Enchantment> testEnchantment = EnchantmentUtils.getEnchantmentOne(stack);
                return Objects.equals(this.enchantment, testEnchantment);
            } else {
                PotionContentsComponent testPotion = stack.get(DataComponentTypes.POTION_CONTENTS);
                PotionContentsComponent normalizedPotion = testPotion != null && !testPotion.equals(PotionContentsComponent.DEFAULT) ? testPotion : null;
                if (!Objects.equals(this.potionContents, normalizedPotion)) {
                    return false;
                } else {
                    MapIdComponent testMapIdComponent = stack.get(DataComponentTypes.MAP_ID);
                    Integer testMapId = testMapIdComponent != null ? testMapIdComponent.id() : null;
                    return Objects.equals(this.mapId, testMapId) && Objects.equals(this.ominousBottleAmplifier, getOminousBottleAmplifier(stack));
                }
            }
        } else {
            return false;
        }
    }

    public int getMaxStackSize() {
        return this.item.getMaxCount() * 27;
    }

    @Override
    public boolean equals(Object other) {
        if (other != null && this.getClass() == other.getClass()) {
            ItemBo itemBo = (ItemBo)other;
            return Objects.equals(this.item, itemBo.item)
                && Objects.equals(this.name, itemBo.name)
                && Objects.equals(this.enchantment, itemBo.enchantment)
                && Objects.equals(this.potionContents, itemBo.potionContents)
                && Objects.equals(this.mapId, itemBo.mapId)
                && Objects.equals(this.ominousBottleAmplifier, itemBo.ominousBottleAmplifier);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(this.item);
        result = 31 * result + Objects.hashCode(this.name);
        result = 31 * result + Objects.hashCode(this.enchantment);
        result = 31 * result + Objects.hashCode(this.potionContents);
        result = 31 * result + Objects.hashCode(this.mapId);
        return 31 * result + Objects.hashCode(this.ominousBottleAmplifier);
    }
}
