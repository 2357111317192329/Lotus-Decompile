package com.xiaohe66.mc.meteor.lotus.modules.clearup;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * 散装物品整理映射：目标物品 -> 忽略整理的关联物品集合。
 */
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
    public CompoundTag toTag() {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("targetItem", BuiltInRegistries.ITEM.getKey(this.targetItem).toString());
        ListTag relatedList = new ListTag();
        for (Item relatedItem : this.relatedItems) {
            CompoundTag element = new CompoundTag();
            element.putString("id", BuiltInRegistries.ITEM.getKey(relatedItem).toString());
            relatedList.add(element);
        }
        nbt.put("relatedItems", relatedList);
        nbt.putBoolean("enabled", this.enabled);
        return nbt;
    }

    /**
     * 从 nbt 载入映射内容（{@link #fromTag(CompoundTag)} 的实现）。
     */
    public ClearUpMapping loadFromTag(CompoundTag nbt) {
        Identifier targetId = Identifier.tryParse(nbt.getStringOr("targetItem", ""));
        this.targetItem = targetId != null ? BuiltInRegistries.ITEM.getValue(targetId) : Items.AIR;
        this.relatedItems = new HashSet<>();
        for (Tag element : nbt.getListOrEmpty("relatedItems")) {
            if (element instanceof CompoundTag elementCompound) {
                Identifier relatedId = Identifier.tryParse(elementCompound.getStringOr("id", ""));
                if (relatedId != null) {
                    this.relatedItems.add(BuiltInRegistries.ITEM.getValue(relatedId));
                }
            }
        }
        this.enabled = nbt.getBooleanOr("enabled", true);
        return this;
    }

    @Override
    public ClearUpMapping fromTag(CompoundTag nbt) {
        return this.loadFromTag(nbt);
    }
}
