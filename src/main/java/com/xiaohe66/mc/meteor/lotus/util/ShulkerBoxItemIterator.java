package com.xiaohe66.mc.meteor.lotus.util;

import java.util.Iterator;
import net.minecraft.world.item.ItemStack;

class ShulkerBoxItemIterator implements Iterator<ItemStack> {
    final ItemStack[] stacks;

    final ShulkerBoxReader reader;

    int index;

    ShulkerBoxItemIterator(ShulkerBoxReader reader) {
        this.reader = reader;
        this.stacks = this.reader.cacheItemStackArr;
        this.index = 0;
    }

    @Override
    public boolean hasNext() {
        return this.index < this.stacks.length;
    }

    public ItemStack next() {
        return this.stacks[this.index++].copy();
    }
}
