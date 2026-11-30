package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.mixin.ContainerComponentAccessor;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.collection.DefaultedList;

public class ShulkerBoxReader implements Iterable<ItemStack> {
   private final ItemStack stack;
   ItemStack[] stacks;
   private boolean c = true;
   private ItemBo itemBo;
   private Map<ItemBo, Integer> numberByItemBo;
   private ItemStack stack2;
   private List<ItemStack> stacks2;

   public ShulkerBoxReader(ItemStack stack) {
      if (stack != null && HeItemUtils.a(stack.getItem())) {
         this.stack = stack;
      } else {
         throw new IllegalArgumentException("ItemStack is not a ShulkerBox");
      }
   }

   public boolean a() {
      this.n();
      return this.c;
   }

   public boolean a(ItemBo itemBo2) {
      for (ItemStack stack3 : this.n()) {
         if (new ItemBo(stack3).equals(itemBo2)) {
            return true;
         }
      }

      return false;
   }

   public boolean b(ItemBo itemBo2) {
      for (ItemStack stack3 : this.n()) {
         if (new ItemBo(stack3, true).equals(itemBo2)) {
            return true;
         }
      }

      return false;
   }

   public ItemBo b() {
      if (this.itemBo != null) {
         return this.itemBo;
      } else {
         this.itemBo = ItemBo.a;

         for (ItemStack stack3 : this.n()) {
            if (!stack3.isEmpty()) {
               this.itemBo = new ItemBo(stack3);
            }
         }

         return this.itemBo;
      }
   }

   @Deprecated
   public Item c() {
      for (ItemStack stack3 : this.n()) {
         if (!stack3.isEmpty()) {
            return stack3.getItem();
         }
      }

      return Items.AIR;
   }

   public boolean d() {
      if (this.a()) {
         return false;
      } else {
         Map<ItemBo, Integer> numberByItemBo2 = this.i();
         return numberByItemBo2.size() == 1;
      }
   }

   public Set<ItemBo> e() {
      return Arrays.stream(this.n()).map(ItemBo::new).collect(Collectors.toSet());
   }

   @Deprecated
   public Set<Item> f() {
      return Arrays.stream(this.n()).<Item>map(ItemStack::getItem).collect(Collectors.toSet());
   }

   public ItemStack g() {
      if (this.stack2 != null) {
         return this.stack2;
      } else {
         Map<ItemBo, Integer> numberByItemBo2 = this.i();
         double decimalValue = 0.0;
         Entry entry = null;

         for (Entry entry2 : numberByItemBo2.entrySet()) {
            ItemBo itemBo2 = (ItemBo)entry2.getKey();
            double maxCount = ((Integer)entry2.getValue()).doubleValue() / itemBo2.a().getMaxCount();
            if (maxCount > decimalValue) {
               decimalValue = maxCount;
               entry = entry2;
            }
         }

         this.stack2 = Items.AIR.getDefaultStack();
         if (entry != null) {
            ItemBo itemBo3 = (ItemBo)entry.getKey();

            for (ItemStack stack3 : this.n()) {
               if (!stack3.isEmpty() && new ItemBo(stack3).equals(itemBo3)) {
                  ItemStack stack4 = stack3.copy();
                  stack4.setCount((Integer)entry.getValue());
                  this.stack2 = stack4;
               }
            }
         }

         return this.stack2;
      }
   }

   public List<ItemStack> h() {
      if (this.stacks2 == null) {
         ItemStack[] stacks3 = this.n();
         LinkedHashMap<ShulkerBoxItemKey, ItemStack> stackByShulkerBoxItemKey = new LinkedHashMap<>();

         for (ItemStack stack3 : stacks3) {
            if (!stack3.isEmpty()) {
               ShulkerBoxItemKey shulkerBoxItemKey = new ShulkerBoxItemKey(stack3.getItem(), stack3.getComponents());
               ItemStack stack4 = stackByShulkerBoxItemKey.computeIfAbsent(shulkerBoxItemKey, shulkerBoxItemKey2 -> stack3.copyAndEmpty());
               int count = stack4.getCount() + stack3.getCount();
               stack4.setCount(count);
            }
         }

         this.stacks2 = new ArrayList<>(stackByShulkerBoxItemKey.values());
      }

      return this.stacks2;
   }

   public Map<ItemBo, Integer> i() {
      if (this.numberByItemBo != null) {
         return this.numberByItemBo;
      } else {
         ItemStack[] stacks3 = this.n();
         this.numberByItemBo = new LinkedHashMap<>();

         for (ItemStack stack3 : stacks3) {
            if (!stack3.isEmpty()) {
               ItemBo itemBo2 = new ItemBo(stack3);
               this.numberByItemBo.merge(itemBo2, stack3.getCount(), Integer::sum);
            }
         }

         return this.numberByItemBo;
      }
   }

   private ItemStack[] n() {
      if (this.stacks == null) {
         ItemStack[] stacks3 = new ItemStack[27];
         Arrays.fill(stacks3, Items.AIR.getDefaultStack());
         ComponentMap componentMap = this.stack.getComponents();
         if (componentMap.contains(DataComponentTypes.CONTAINER)) {
            ContainerComponentAccessor containerComponentAccessor = (ContainerComponentAccessor)(Object)componentMap.get(DataComponentTypes.CONTAINER);
            DefaultedList defaultedList = containerComponentAccessor.meteor$getStacks();

            for (int index = 0; index < defaultedList.size(); index++) {
               stacks3[index] = ((ItemStack)defaultedList.get(index)).copy();
               this.c = false;
            }
         }

         this.stacks = stacks3;
      }

      return this.stacks;
   }

   public int j() {
      return this.stack.getCount();
   }

   public List<ItemStack> k() {
      return Arrays.asList(this.n());
   }

   public int l() {
      Item item = this.stack.getItem();
      if (item == Items.WHITE_SHULKER_BOX) {
         return -393218;
      } else if (item == Items.ORANGE_SHULKER_BOX) {
         return -425955;
      } else if (item == Items.MAGENTA_SHULKER_BOX) {
         return -3715395;
      } else if (item == Items.LIGHT_BLUE_SHULKER_BOX) {
         return -12930086;
      } else if (item == Items.YELLOW_SHULKER_BOX) {
         return -75715;
      } else if (item == Items.LIME_SHULKER_BOX) {
         return -8337633;
      } else if (item == Items.PINK_SHULKER_BOX) {
         return -816214;
      } else if (item == Items.GRAY_SHULKER_BOX) {
         return -12103854;
      } else if (item == Items.LIGHT_GRAY_SHULKER_BOX) {
         return -6447721;
      } else if (item == Items.CYAN_SHULKER_BOX) {
         return -15295332;
      } else if (item == Items.PURPLE_SHULKER_BOX) {
         return -7785800;
      } else if (item == Items.BLUE_SHULKER_BOX) {
         return -12827478;
      } else if (item == Items.BROWN_SHULKER_BOX) {
         return -8170446;
      } else if (item == Items.GREEN_SHULKER_BOX) {
         return -10585066;
      } else if (item == Items.RED_SHULKER_BOX) {
         return -5231066;
      } else {
         return item == Items.BLACK_SHULKER_BOX ? -14869215 : -6728784;
      }
   }

   public boolean a(List<ItemQty> itemQtyList) {
      ItemStack[] stacks3 = this.n();
      if (stacks3.length != itemQtyList.size()) {
         return false;
      } else {
         for (int index = 0; index < stacks3.length; index++) {
            ItemQty itemQty = new ItemQty(stacks3[index]);
            ItemQty itemQty2 = (ItemQty)itemQtyList.get(index);
            if (!Objects.equals(itemQty, itemQty2)) {
               return false;
            }
         }

         return true;
      }
   }

   @Override
   public Iterator<ItemStack> iterator() { return m(); }

   public Iterator<ItemStack> m() {
      this.n();
      return new ShulkerBoxItemIterator(this);
   }
}
