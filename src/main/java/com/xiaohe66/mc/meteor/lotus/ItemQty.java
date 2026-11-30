package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.item.ItemStack;

public class ItemQty {
   private final ItemBo item;
   private int quantity;

   public ItemQty(ItemStack stack) {
      this(new ItemBo(stack), stack.getCount());
   }

   public ItemQty(ItemBo itemBo) {
      this.item = itemBo;
   }

   @Override
   public boolean equals(Object other) {
      if (other != null && this.getClass() == other.getClass()) {
         ItemQty itemQty = (ItemQty)other;
         return this.quantity == itemQty.quantity && Objects.equals(this.item, itemQty.item);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int number = Objects.hashCode(this.item);
      return 31 * number + this.quantity;
   }

   public ItemQty(ItemBo itemBo, int number) {
      this.item = itemBo;
      this.quantity = number;
   }

   public ItemBo getItem() {
      return this.item;
   }

   public int getQuantity() {
      return this.quantity;
   }

   public void setQuantity(int number) {
      this.quantity = number;
   }
}
