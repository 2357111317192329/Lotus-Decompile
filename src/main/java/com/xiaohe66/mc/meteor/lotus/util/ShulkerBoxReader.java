package com.xiaohe66.mc.meteor.lotus.util;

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
import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.collection.DefaultedList;

public class ShulkerBoxReader implements Iterable<ItemStack> {
    private final ItemStack boxItemStack;

    ItemStack[] cacheItemStackArr;

    private boolean empty = true;

    private ItemBo itemBo;

    private Map<ItemBo, Integer> numberByItemBo;

    private ItemStack maximumItemStack;

    private List<ItemStack> condensedList;

    public ShulkerBoxReader(ItemStack stack) {
        if (stack == null || !HeItemUtils.isShulkerBox(stack.getItem())) {
            throw new IllegalArgumentException("ItemStack is not a ShulkerBox");
        }

        this.boxItemStack = stack;
    }

    public boolean isEmpty() {
        this.readItemStackArr();
        return this.empty;
    }

    public boolean hasItem(ItemBo itemBo) {
        for (ItemStack stack : this.readItemStackArr()) {
            if (new ItemBo(stack).equals(itemBo)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasItemNamed(ItemBo itemBo) {
        for (ItemStack stack : this.readItemStackArr()) {
            if (new ItemBo(stack, true).equals(itemBo)) {
                return true;
            }
        }

        return false;
    }

    public ItemBo getFirstItemBo() {
        if (this.itemBo != null) {
            return this.itemBo;
        } else {
            this.itemBo = new ItemBo(Items.AIR.getDefaultStack());

            for (ItemStack stack : this.readItemStackArr()) {
                if (!stack.isEmpty()) {
                    this.itemBo = new ItemBo(stack);
                }
            }

            return this.itemBo;
        }
    }

    @Deprecated
    public Item getFirstItem() {
        for (ItemStack stack : this.readItemStackArr()) {
            if (!stack.isEmpty()) {
                return stack.getItem();
            }
        }

        return Items.AIR;
    }

    public boolean isSameItem() {
        if (this.isEmpty()) {
            return false;
        } else {
            Map<ItemBo, Integer> itemQtyMap = this.readItemQtyMap();
            return itemQtyMap.size() == 1;
        }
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
        } else {
            Map<ItemBo, Integer> itemQtyMap = this.readItemQtyMap();
            double maxRatio = 0.0;
            Entry<ItemBo, Integer> resultEntry = null;

            for (Entry<ItemBo, Integer> entry : itemQtyMap.entrySet()) {
                ItemBo itemBo = entry.getKey();
                double ratio = entry.getValue().doubleValue() / itemBo.getItem().getMaxCount();

                if (ratio > maxRatio) {
                    maxRatio = ratio;
                    resultEntry = entry;
                }
            }

            this.maximumItemStack = Items.AIR.getDefaultStack();

            if (resultEntry != null) {
                ItemBo targetItemBo = resultEntry.getKey();

                for (ItemStack stack : this.readItemStackArr()) {
                    if (!stack.isEmpty() && new ItemBo(stack).equals(targetItemBo)) {
                        ItemStack stack2 = stack.copy();
                        stack2.setCount(resultEntry.getValue());
                        this.maximumItemStack = stack2;
                    }
                }
            }

            return this.maximumItemStack;
        }
    }

    public List<ItemStack> getCondensed() {
        if (this.condensedList == null) {
            ItemStack[] itemStacks = this.readItemStackArr();
            LinkedHashMap<ShulkerBoxItemKey, ItemStack> stackByShulkerBoxItemKey = new LinkedHashMap<>();

            for (ItemStack stack : itemStacks) {
                if (!stack.isEmpty()) {
                    ShulkerBoxItemKey shulkerBoxItemKey = new ShulkerBoxItemKey(stack.getItem(), stack.getComponents());
                    ItemStack condensedStack = stackByShulkerBoxItemKey.computeIfAbsent(shulkerBoxItemKey, key -> stack.copyAndEmpty());
                    int count = condensedStack.getCount() + stack.getCount();
                    condensedStack.setCount(count);
                }
            }

            this.condensedList = new ArrayList<>(stackByShulkerBoxItemKey.values());
        }

        return this.condensedList;
    }

    public Map<ItemBo, Integer> readItemQtyMap() {
        if (this.numberByItemBo != null) {
            return this.numberByItemBo;
        } else {
            ItemStack[] itemStacks = this.readItemStackArr();
            this.numberByItemBo = new LinkedHashMap<>();

            for (ItemStack stack : itemStacks) {
                if (!stack.isEmpty()) {
                    ItemBo itemBo = new ItemBo(stack);
                    this.numberByItemBo.merge(itemBo, stack.getCount(), Integer::sum);
                }
            }

            return this.numberByItemBo;
        }
    }

    private ItemStack[] readItemStackArr() {
        if (this.cacheItemStackArr == null) {
            ItemStack[] itemStacks = new ItemStack[27];
            Arrays.fill(itemStacks, Items.AIR.getDefaultStack());
            ComponentMap componentMap = this.boxItemStack.getComponents();

            if (componentMap.contains(DataComponentTypes.CONTAINER)) {
                ContainerComponentAccessor containerComponentAccessor = (ContainerComponentAccessor) (Object) componentMap.get(DataComponentTypes.CONTAINER);
                DefaultedList<ItemStack> defaultedList = containerComponentAccessor.meteor$getStacks();

                for (int index = 0; index < defaultedList.size(); index++) {
                    itemStacks[index] = defaultedList.get(index).copy();
                    this.empty = false;
                }
            }

            this.cacheItemStackArr = itemStacks;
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
        Item item = this.boxItemStack.getItem();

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

    public boolean matchesQtyTemplate(List<ItemQty> itemQtyList) {
        ItemStack[] itemStacks = this.readItemStackArr();

        if (itemStacks.length != itemQtyList.size()) {
            return false;
        } else {
            for (int index = 0; index < itemStacks.length; index++) {
                ItemQty itemQty = new ItemQty(itemStacks[index]);
                ItemQty templateQty = itemQtyList.get(index);

                if (!Objects.equals(itemQty, templateQty)) {
                    return false;
                }
            }

            return true;
        }
    }

    @Override
    public Iterator<ItemStack> iterator() {
        return getIterator();
    }

    public Iterator<ItemStack> getIterator() {
        this.readItemStackArr();
        return new ShulkerBoxItemIterator(this);
    }
}
