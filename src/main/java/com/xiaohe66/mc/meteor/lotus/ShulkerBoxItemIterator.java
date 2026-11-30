package com.xiaohe66.mc.meteor.lotus;

import java.util.Iterator;
import net.minecraft.item.ItemStack;

class ShulkerBoxItemIterator implements Iterator<ItemStack> {
   final ItemStack[] stacks;
   int b;
   // $VF: synthetic field
   final ShulkerBoxReader shulkerBoxReader;

   ShulkerBoxItemIterator(ShulkerBoxReader shulkerBoxReader) {
      this.shulkerBoxReader = shulkerBoxReader;
      this.stacks = this.shulkerBoxReader.stacks;
      this.b = 0;
   }

   @Override
   public boolean hasNext() {
      return this.b < this.stacks.length;
   }

   public ItemStack next() {
      return this.stacks[this.b++].copy();
   }
}
