package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.item.ItemStack;

record BoxPreviewItemCell(int cellX, int cellY, int cellSize, int itemX, int itemY, int index, ItemStack stack) {
   public final String a() { return toString(); }
   public int b() { return cellX; }
   public int c() { return cellY; }
   public int d() { return cellSize; }
   public int e() { return itemX; }
   public int f() { return itemY; }
   public int g() { return index; }
   public ItemStack h() { return stack; }
}
