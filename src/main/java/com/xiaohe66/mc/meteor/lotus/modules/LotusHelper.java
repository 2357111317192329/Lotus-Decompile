package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.util.Const;

import java.util.LinkedHashSet;
import java.util.Set;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;

public class LotusHelper extends Module {
    private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
    public final Setting<LotusHelperMode> serverIdMode = this.sgGeneral.add(new EnumSetting.Builder<LotusHelperMode>()
        .name("服务器标识方式")
        .description("保存数据时, 文件夹的命名方式")
        .defaultValue(LotusHelperMode.NAME)
        .build());
    public final Setting<String> lockedSlots = this.sgGeneral.add(new StringSetting.Builder()
        .name("锁定物品栏")
        .description("锁定的物品栏, 仓库管理时不操作该栏位的物品")
        .onChanged(this::onLockedSlotsChanged)
        .defaultValue("0,1,2,8")
        .build());
    private final Set<Integer> lockedSlotSet = new LinkedHashSet<>();

    public LotusHelper() {
        super(Const.CATEGORY, "Lotus助手", "Lotus插件的辅助功能");
    }

    private void onLockedSlotsChanged(String value) {
        if (value == null || value.isBlank()) {
            return;
        }

        this.lockedSlotSet.clear();
        String[] parts = value.trim().split(",");

        for (String part : parts) {
            try {
                int slot = Integer.parseInt(part);
                if (slot >= 0 && slot < 36) {
                    this.lockedSlotSet.add(slot);
                }
            } catch (NumberFormatException e) {
            }
        }

        this.warning("新的锁定位: {}", this.lockedSlotSet);
    }

    public Set<Integer> getLockedSlots() {
        return this.lockedSlotSet;
    }
}
