/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.modules.villager;

import java.util.function.Consumer;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;

/**
 * 職業勾選框的渲染載體。
 * 值無實際意義(恆為false), 由自訂 widget factory 依職業列表順序渲染勾選框。
 * 勾選框綁定到各職業 warp 的 openSetting。
 */
public class ProfessionRosterSetting extends Setting<Boolean> {
    public ProfessionRosterSetting(String name, String description, Consumer<Boolean> onChanged, Consumer<Setting<Boolean>> onModuleActivated, IVisible visible) {
        super(name, description, Boolean.FALSE, onChanged, onModuleActivated, visible);
    }

    @Override
    protected Boolean parseImpl(String str) {
        return null;
    }

    @Override
    protected boolean isValueValid(Boolean value) {
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return tag;
    }

    @Override
    public Boolean load(CompoundTag tag) {
        return Boolean.FALSE;
    }

    @Override
    public void resetImpl() {
        value = Boolean.FALSE;
    }

    public static class Builder extends Setting.SettingBuilder<Builder, Boolean, ProfessionRosterSetting> {
        public Builder() {
            super(Boolean.FALSE);
        }

        @Override
        public ProfessionRosterSetting build() {
            return new ProfessionRosterSetting(name, description, onChanged, onModuleActivated, visible);
        }
    }
}