package com.xiaohe66.mc.meteor.lotus.bo;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

public class ItemQty {
    private final ItemBo item;
    private int count;

    public ItemQty(ItemStack stack) {
        this(new ItemBo(stack), stack.getCount());
    }

    public ItemQty(ItemBo item) {
        this.item = item;
    }

    public ItemQty(ItemBo item, int count) {
        this.item = item;
        this.count = count;
    }

    public ItemBo getItem() {
        return this.item;
    }

    public int getCount() {
        return this.count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    @Override
    public boolean equals(Object other) {
        if (other != null && this.getClass() == other.getClass()) {
            ItemQty itemQty = (ItemQty)other;
            return this.count == itemQty.count && Objects.equals(this.item, itemQty.item);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(this.item);
        return 31 * result + this.count;
    }
}
