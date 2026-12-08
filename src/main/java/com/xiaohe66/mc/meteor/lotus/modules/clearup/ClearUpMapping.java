package com.xiaohe66.mc.meteor.lotus.modules.clearup;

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
    public NbtCompound toTag() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("targetItem", Registries.ITEM.getId(this.targetItem).toString());
        NbtList relatedList = new NbtList();
        for (Item relatedItem : this.relatedItems) {
            NbtCompound element = new NbtCompound();
            element.putString("id", Registries.ITEM.getId(relatedItem).toString());
            relatedList.add(element);
        }
        nbt.put("relatedItems", relatedList);
        nbt.putBoolean("enabled", this.enabled);
        return nbt;
    }

    /**
     * 从 nbt 载入映射内容（{@link #fromTag(NbtCompound)} 的实现）。
     */
    public ClearUpMapping loadFromTag(NbtCompound nbt) {
        Identifier targetId = Identifier.tryParse(nbt.getString("targetItem", ""));
        this.targetItem = targetId != null ? Registries.ITEM.get(targetId) : Items.AIR;
        this.relatedItems = new HashSet<>();
        for (NbtElement element : nbt.getListOrEmpty("relatedItems")) {
            if (element instanceof NbtCompound elementCompound) {
                Identifier relatedId = Identifier.tryParse(elementCompound.getString("id", ""));
                if (relatedId != null) {
                    this.relatedItems.add(Registries.ITEM.get(relatedId));
                }
            }
        }
        this.enabled = nbt.getBoolean("enabled", true);
        return this;
    }

    @Override
    public ClearUpMapping fromTag(NbtCompound nbt) {
        return this.loadFromTag(nbt);
    }
}
