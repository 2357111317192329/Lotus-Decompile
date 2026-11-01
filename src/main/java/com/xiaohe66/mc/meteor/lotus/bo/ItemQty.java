package com.xiaohe66.mc.meteor.lotus.bo;

import net.minecraft.item.ItemStack;
import java.util.Objects;

public class ItemQty {
   private final ItemBo item;
   private int count;

   public ItemQty(ItemStack stack) {
      this(new ItemBo(stack), stack.getCount());
   }

   public ItemQty(ItemBo item) {
      this.item = item;
   }

   @Override
   public boolean equals(Object o) {
      if (o != null && this.getClass() == o.getClass()) {
         ItemQty var2 = (ItemQty)o;
         return this.count == var2.count && Objects.equals(this.item, var2.item);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int var1 = Objects.hashCode(this.item);
      return 31 * var1 + this.count;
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
}
