package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.world.item.ItemStack;

/**
 * 盒子預覽中的一個物品格：
 * x/y 為格子左上角（命中判定用），size 為格子邊長，
 * fillX/fillY 為 16x16 高亮填色的左上角，index 為物品在容器／收納袋中的索引。
 */
record BoxPreviewItemCell(int x, int y, int size, int fillX, int fillY, int index, ItemStack stack) {
}
