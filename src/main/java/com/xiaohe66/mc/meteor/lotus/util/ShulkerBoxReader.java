package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.collection.DefaultedList;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.ItemQty;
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

public class ShulkerBoxReader implements Iterable<ItemStack> {
   private final ItemStack boxItemStack;
   private ItemStack[] cacheItemStackArr;
   private boolean empty = true;
   private ItemBo firstItemBo;
   private Map<ItemBo, Integer> itemQtyMap;
   private ItemStack maximumItemStack;
   private List<ItemStack> condensedList;

   public ShulkerBoxReader(ItemStack boxItemStack) {
      if (boxItemStack != null && HeItemUtils.isShulkerBox(boxItemStack.getItem())) {
         this.boxItemStack = boxItemStack;
      } else {
         throw new IllegalArgumentException("ItemStack is not a ShulkerBox");
      }
   }

   public boolean isEmpty() {
      this.readItemStackArr();
      return this.empty;
   }

   public boolean hasItem(ItemBo itemBo) {
      for (ItemStack var5 : this.readItemStackArr()) {
         if (new ItemBo(var5).equals(itemBo)) {
            return true;
         }
      }

      return false;
   }

   public boolean hasItemNamed(ItemBo itemBo) {
      for (ItemStack var5 : this.readItemStackArr()) {
         if (new ItemBo(var5, true).equals(itemBo)) {
            return true;
         }
      }

      return false;
   }

   public ItemBo getFirstItemBo() {
      if (this.firstItemBo != null) {
         return this.firstItemBo;
      }

      this.firstItemBo = ItemBo.AIR;

      for (ItemStack var4 : this.readItemStackArr()) {
         if (!var4.isEmpty()) {
            this.firstItemBo = new ItemBo(var4);
         }
      }

      return this.firstItemBo;
   }

   @Deprecated
   public Item getFirstItem() {
      for (ItemStack var4 : this.readItemStackArr()) {
         if (!var4.isEmpty()) {
            return var4.getItem();
         }
      }

      return Items.AIR;
   }

   public boolean isSameItem() {
      if (this.isEmpty()) {
         return false;
      }

      Map var1 = this.readItemQtyMap();
      return var1.size() == 1;
   }

   public Set<ItemBo> getItemBoSet() {
      return Arrays.stream(this.readItemStackArr()).map(ItemBo::new).collect(Collectors.toSet());
   }

   @Deprecated
   public Set<Item> getItemSet() {
      return Arrays.stream(this.readItemStackArr()).<Item>map(ItemStack::getItem).collect(Collectors.toSet());
   }

   public ItemStack getMaximumItem() {
      if (this.maximumItemStack != null) {
         return this.maximumItemStack;
      }

      Map<ItemBo, Integer> var1 = this.readItemQtyMap();
      double var2 = 0.0;
      Entry var4 = null;

      for (Entry var6 : var1.entrySet()) {
         ItemBo var7 = (ItemBo)var6.getKey();
         double var8 = ((Integer)var6.getValue()).doubleValue() / var7.getItem().getMaxCount();
         if (var8 > var2) {
            var2 = var8;
            var4 = var6;
         }
      }

      this.maximumItemStack = Items.AIR.getDefaultStack();
      if (var4 != null) {
         ItemBo var11 = (ItemBo)var4.getKey();

         for (ItemStack var9 : this.readItemStackArr()) {
            if (!var9.isEmpty() && new ItemBo(var9).equals(var11)) {
               ItemStack var10 = var9.copy();
               var10.setCount((Integer)var4.getValue());
               this.maximumItemStack = var10;
            }
         }
      }

      return this.maximumItemStack;
   }

   public List<ItemStack> getCondensed() {
      if (this.condensedList == null) {
         ItemStack[] var1 = this.readItemStackArr();
         Map<ShulkerBoxReader.ShulkerEntry, ItemStack> var2 = new LinkedHashMap<>();

         for (ItemStack var6 : var1) {
            if (!var6.isEmpty()) {
               ShulkerBoxReader.ShulkerEntry var7 = new ShulkerBoxReader.ShulkerEntry(var6.getItem(), var6.getComponents());
               ItemStack var8 = var2.computeIfAbsent(var7, var10 -> var6.copyAndEmpty());
               int var9 = var8.getCount() + var6.getCount();
               var8.setCount(var9);
            }
         }

         this.condensedList = new ArrayList<>(var2.values());
      }

      return this.condensedList;
   }

   public Map<ItemBo, Integer> readItemQtyMap() {
      if (this.itemQtyMap != null) {
         return this.itemQtyMap;
      }

      ItemStack[] var1 = this.readItemStackArr();
      this.itemQtyMap = new LinkedHashMap<>();

      for (ItemStack var5 : var1) {
         if (!var5.isEmpty()) {
            ItemBo var6 = new ItemBo(var5);
            this.itemQtyMap.merge(var6, var5.getCount(), Integer::sum);
         }
      }

      return this.itemQtyMap;
   }

   private ItemStack[] readItemStackArr() {
      if (this.cacheItemStackArr == null) {
         ItemStack[] var1 = new ItemStack[27];
         Arrays.fill(var1, Items.AIR.getDefaultStack());
         ComponentMap var2 = this.boxItemStack.getComponents();
         if (var2.contains(DataComponentTypes.CONTAINER)) {
            ContainerComponentAccessor var3 = (ContainerComponentAccessor)(Object)var2.get(DataComponentTypes.CONTAINER);
            DefaultedList var4 = var3.meteor$getStacks();

            for (int var5 = 0; var5 < var4.size(); var5++) {
               var1[var5] = ((ItemStack)var4.get(var5)).copy();
               this.empty = false;
            }
         }

         this.cacheItemStackArr = var1;
      }

      return this.cacheItemStackArr;
   }

   public int getOriginItemStackCount() {
      return this.boxItemStack.getCount();
   }

   public List<ItemStack> getStacks() {
      return Arrays.asList(this.readItemStackArr());
   }

   public int getColor() {
      Item var1 = this.boxItemStack.getItem();
      if (var1 == Items.WHITE_SHULKER_BOX) {
         return -393218;
      } else if (var1 == Items.ORANGE_SHULKER_BOX) {
         return -425955;
      } else if (var1 == Items.MAGENTA_SHULKER_BOX) {
         return -3715395;
      } else if (var1 == Items.LIGHT_BLUE_SHULKER_BOX) {
         return -12930086;
      } else if (var1 == Items.YELLOW_SHULKER_BOX) {
         return -75715;
      } else if (var1 == Items.LIME_SHULKER_BOX) {
         return -8337633;
      } else if (var1 == Items.PINK_SHULKER_BOX) {
         return -816214;
      } else if (var1 == Items.GRAY_SHULKER_BOX) {
         return -12103854;
      } else if (var1 == Items.LIGHT_GRAY_SHULKER_BOX) {
         return -6447721;
      } else if (var1 == Items.CYAN_SHULKER_BOX) {
         return -15295332;
      } else if (var1 == Items.PURPLE_SHULKER_BOX) {
         return -7785800;
      } else if (var1 == Items.BLUE_SHULKER_BOX) {
         return -12827478;
      } else if (var1 == Items.BROWN_SHULKER_BOX) {
         return -8170446;
      } else if (var1 == Items.GREEN_SHULKER_BOX) {
         return -10585066;
      } else if (var1 == Items.RED_SHULKER_BOX) {
         return -5231066;
      } else {
         return var1 == Items.BLACK_SHULKER_BOX ? -14869215 : -6728784;
      }
   }

   public boolean matchesQtyTemplate(List<ItemQty> templateItems) {
      ItemStack[] var2 = this.readItemStackArr();
      if (var2.length != templateItems.size()) {
         return false;
      }

      for (int var3 = 0; var3 < var2.length; var3++) {
         ItemQty var4 = new ItemQty(var2[var3]);
         ItemQty var5 = (ItemQty)templateItems.get(var3);
         if (!Objects.equals(var4, var5)) {
            return false;
         }
      }

      return true;
   }

   @Override
   public Iterator<ItemStack> iterator() {
      this.readItemStackArr();
      return new Iterator<ItemStack>() {
         final ItemStack[] cacheItemStackArr;
         int i;

         {
            this.cacheItemStackArr = ShulkerBoxReader.this.cacheItemStackArr;
            this.i = 0;
         }

         @Override
         public boolean hasNext() {
            return this.i < this.cacheItemStackArr.length;
         }

         public ItemStack next() {
            return this.cacheItemStackArr[this.i++].copy();
         }
      };
   }

   record ShulkerEntry(Item item, ComponentMap components) {
      @Override
      public boolean equals(Object var1) {
         return var1 instanceof ShulkerBoxReader.ShulkerEntry(Item var3, ComponentMap var2) && this.item == var3 && Objects.equals(this.components, var2);
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.item, this.components);
      }
   }
}
