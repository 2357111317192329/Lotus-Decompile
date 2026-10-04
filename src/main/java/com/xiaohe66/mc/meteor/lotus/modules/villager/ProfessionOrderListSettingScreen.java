/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.modules.villager;

import java.util.List;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.DisplayItemUtils;
import net.minecraft.world.item.ItemStack;

public class ProfessionOrderListSettingScreen extends WindowScreen {
    private final Setting<List<VillagerType>> setting;
    private WTable table;

    public ProfessionOrderListSettingScreen(GuiTheme theme, Setting<List<VillagerType>> setting) {
        super(theme, "职业顺序设置");
        this.setting = setting;
    }

    @Override
    public void initWidgets() {
        add(theme.label("调整职业顺序: 越靠上交易优先级越高, 且前N个职业会在设置中显示单独的交易配置")).expandX();
        table = add(theme.table()).expandX().widget();
        initTable();
    }

    private void initTable() {
        table.clear();
        List<VillagerType> order = setting.get();

        table.add(theme.label("顺序")).expandCellX();
        table.add(theme.label("职业"));
        table.add(theme.label(""));
        table.add(theme.label(""));
        table.row();

        for (int i = 0; i < order.size(); i++) {
            int index = i;
            VillagerType type = order.get(i);

            table.add(theme.label(String.valueOf(i + 1))).expandCellX();
            table.add(theme.itemWithLabel(toStack(type), type.name()));

            WButton up = table.add(theme.button("上移")).widget();
            up.action = () -> {
                if (index <= 0) return;
                setting.get().remove(index);
                setting.get().add(index - 1, type);
                setting.onChanged();
                initTable();
            };
            up.tooltip = "向上移动(提高优先级)";

            WButton down = table.add(theme.button("下移")).widget();
            down.action = () -> {
                if (index >= setting.get().size() - 1) return;
                setting.get().remove(index);
                setting.get().add(index + 1, type);
                setting.onChanged();
                initTable();
            };
            down.tooltip = "向下移动(降低优先级)";

            table.row();
        }

        if (!order.isEmpty()) {
            table.add(theme.horizontalSeparator()).expandX();
            table.row();
        }

        WButton reset = table.add(theme.button(GuiRenderer.RESET)).widget();
        reset.action = () -> {
            setting.reset();
            initTable();
        };
        reset.tooltip = "Reset";
    }

    private ItemStack toStack(VillagerType type) {
        return DisplayItemUtils.toStack(type.getItem());
    }
}