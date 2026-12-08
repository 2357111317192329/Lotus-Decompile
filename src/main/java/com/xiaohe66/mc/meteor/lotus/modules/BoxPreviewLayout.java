package com.xiaohe66.mc.meteor.lotus.modules;

import java.util.ArrayList;
import java.util.List;

/**
 * 盒子預覽其中一層的排版狀態。
 * x/y 為固定格的錨點，tx/ty/tw/th 由 tooltip positioner 填入實際矩形，
 * rects 為該層內每個物品格的矩形清單。
 */
class BoxPreviewLayout {
    int x;
    int y;
    int tx;
    int ty;
    int tw;
    int th;
    final List<BoxPreviewItemCell> rects = new ArrayList<>();

    BoxPreviewLayout() {
    }

    boolean isPointInTooltip(int mouseX, int mouseY) {
        return mouseX >= this.tx && mouseX < this.tx + this.tw && mouseY >= this.ty && mouseY < this.ty + this.th;
    }
}
