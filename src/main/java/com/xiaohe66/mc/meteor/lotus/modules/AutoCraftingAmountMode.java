package com.xiaohe66.mc.meteor.lotus.modules;

public enum AutoCraftingAmountMode {
    一速,
    二速,
    三速;

    public int getGunpowderCount() {
        return this.ordinal() + 1;
    }
}
