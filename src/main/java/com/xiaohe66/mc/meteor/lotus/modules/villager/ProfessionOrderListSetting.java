/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.modules.villager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public class ProfessionOrderListSetting extends Setting<List<VillagerType>> {
    public ProfessionOrderListSetting(String name, String description, List<VillagerType> defaultValue, Consumer<List<VillagerType>> onChanged, Consumer<Setting<List<VillagerType>>> onModuleActivated, IVisible visible) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);
    }

    @Override
    protected List<VillagerType> parseImpl(String str) {
        List<VillagerType> list = new ArrayList<VillagerType>();
        try {
            for (String part : str.split(",")) {
                list.add(VillagerType.valueOf(part.trim()));
            }
        }
        catch (Exception exception) {
            // ignore
        }
        return list;
    }

    @Override
    protected boolean isValueValid(List<VillagerType> value) {
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag valueTag = new ListTag();
        for (VillagerType type : get()) {
            CompoundTag typeTag = new CompoundTag();
            typeTag.putString("type", type.name());
            valueTag.add(typeTag);
        }
        tag.put("value", valueTag);
        return tag;
    }

    @Override
    public List<VillagerType> load(CompoundTag tag) {
        get().clear();
        ListTag valueTag = tag.getListOrEmpty("value");
        for (Tag tagI : valueTag) {
            CompoundTag typeTag = (CompoundTag)tagI;
            try {
                get().add(VillagerType.valueOf(typeTag.getStringOr("type", "")));
            }
            catch (Exception exception) {
                // ignore
            }
        }
        return get();
    }

    @Override
    public void resetImpl() {
        value = new ArrayList<VillagerType>(defaultValue);
    }

    public static class Builder extends Setting.SettingBuilder<Builder, List<VillagerType>, ProfessionOrderListSetting> {
        public Builder() {
            super(new ArrayList<VillagerType>(0));
        }

        @Override
        public ProfessionOrderListSetting build() {
            return new ProfessionOrderListSetting(name, description, defaultValue, onChanged, onModuleActivated, visible);
        }
    }
}