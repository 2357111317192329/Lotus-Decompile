package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;

public class EnchantmentEquipNode implements EnchantmentNode {
   private final ItemStack stack;

   public EnchantmentEquipNode(ItemStack stack) {
      this.stack = stack;
   }

   @Override
   public int a() {
      return (Integer)this.stack.getOrDefault(DataComponentTypes.REPAIR_COST, 0);
   }

   @Override
   public int b() {
      return 0;
   }

   @Override
   public int c() {
      return 0;
   }

   public String d() {
      return Names.get(this.stack) + "(" + this.a() + ")";
   }
}
