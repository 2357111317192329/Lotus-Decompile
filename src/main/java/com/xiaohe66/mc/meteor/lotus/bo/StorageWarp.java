package com.xiaohe66.mc.meteor.lotus.bo;

import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class StorageWarp {
    private final ItemStack[] stacks;
    private final ShulkerBoxReader[] readers;
    private final Set<ItemBo> items = new HashSet<>();
    private Map<ItemBo, Integer> itemCounts;
    private Map<Item, Map<ItemBo, ItemStack>> shulkerStacks;
    private ItemBo bestItem;
    private ItemStack cachedStack;

    public StorageWarp(ItemStack[] stacks) {
        this.stacks = stacks;
        this.readers = new ShulkerBoxReader[stacks.length];
    }

    public ItemStack getStack(int index) {
        return this.stacks[index];
    }

    public int getSize() {
        return this.stacks.length;
    }

    public ItemStack getStack() {
        if (this.cachedStack != null) {
            return this.cachedStack;
        } else {
            ItemBo itemBo = this.getBestItem();
            ItemStack stack = ItemStack.EMPTY;
            Item item = itemBo.getItem();
            if (HeItemUtils.isShulkerBox(item)) {
                this.initShulkerBoxes();
                Map<ItemBo, ItemStack> stacksByItemBo = this.shulkerStacks.get(item);
                double bestRatio = 0.0;
                Map.Entry<ItemBo, ItemStack> bestEntry = null;

                for (Map.Entry<ItemBo, ItemStack> entry : stacksByItemBo.entrySet()) {
                    double ratio = entry.getValue().getCount() * 1.0 / entry.getKey().getItem().getDefaultMaxStackSize();
                    if (ratio > bestRatio) {
                        bestRatio = ratio;
                        bestEntry = entry;
                    }
                }

                if (bestEntry != null) {
                    stack = bestEntry.getValue();
                }
            } else {
                for (ItemStack candidate : this.stacks) {
                    if (!candidate.isEmpty()) {
                        ItemBo candidateItemBo = new ItemBo(candidate);
                        if (itemBo.equals(candidateItemBo)) {
                            if (stack.isEmpty()) {
                                stack = candidate.copy();
                            } else {
                                stack.setCount(stack.getCount() + candidate.getCount());
                            }
                        }
                    }
                }
            }

            this.cachedStack = stack;
            return this.cachedStack;
        }
    }

    public boolean contains(ItemBo itemBo) {
        this.initItemCounts();
        this.initShulkerBoxes();
        return this.items.contains(itemBo);
    }

    public ItemBo getBestItem() {
        if (this.bestItem == null) {
            this.initItemCounts();
            if (this.itemCounts.isEmpty()) {
                return null;
            }

            double bestRatio = 0.0;
            Map.Entry<ItemBo, Integer> bestEntry = null;

            for (Map.Entry<ItemBo, Integer> entry : this.itemCounts.entrySet()) {
                double ratio = entry.getValue().doubleValue() / entry.getKey().getItem().getDefaultMaxStackSize();
                if (ratio > bestRatio) {
                    bestRatio = ratio;
                    bestEntry = entry;
                }
            }

            this.bestItem = bestEntry == null ? null : bestEntry.getKey();
        }

        return this.bestItem;
    }

    private void initShulkerBoxes() {
        if (this.shulkerStacks == null) {
            this.shulkerStacks = new HashMap<>();

            for (int index = 0; index < this.stacks.length; index++) {
                ItemStack stack = this.stacks[index];
                Item item = stack.getItem();
                if (HeItemUtils.isShulkerBox(item)) {
                    Map<ItemBo, ItemStack> stacksByItemBo = this.shulkerStacks.computeIfAbsent(item, key -> new HashMap<>());
                    if (this.readers[index] == null) {
                        this.readers[index] = new ShulkerBoxReader(stack);
                    }

                    ShulkerBoxReader reader = this.readers[index];

                    for (ItemStack condensedStack : reader.getCondensed()) {
                        ItemBo itemBo = new ItemBo(condensedStack);
                        if (stacksByItemBo.containsKey(itemBo)) {
                            ItemStack existingStack = stacksByItemBo.get(itemBo);
                            existingStack.setCount(existingStack.getCount() + condensedStack.getCount());
                        } else {
                            stacksByItemBo.put(itemBo, condensedStack.copy());
                            this.items.add(itemBo);
                        }
                    }
                }
            }
        }
    }

    private void initItemCounts() {
        if (this.itemCounts == null) {
            this.itemCounts = new LinkedHashMap<>();

            for (ItemStack stack : this.stacks) {
                if (!stack.isEmpty()) {
                    ItemBo itemBo = new ItemBo(stack);
                    this.itemCounts.merge(itemBo, stack.getCount(), Integer::sum);
                    this.items.add(itemBo);
                }
            }
        }
    }
}
