package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class AutoMapCopy extends StepModule {
    private static final int FIRST_BUNDLE_INDEX = 0;
    private static final int SECOND_BUNDLE_INDEX = 1;
    private static final int THIRD_BUNDLE_INDEX = 2;
    private int bundleToCopy;
    private int copiedBundle1;
    private int copiedBundle2;

    public AutoMapCopy() {
        super("M地图画复制", "复制收纳袋中的地图画。要求: 背包有3个收纳袋(1个待复制袋+2个已复制袋); 空地图数量足够。", 3);
        this.addStep(Steps.NEXT, this::checkCopy);
        this.addStep(Steps.USE, this::craftCopy);
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    @Override
    public void onActivate() {
        this.bundleToCopy = -1;
        this.copiedBundle1 = -1;
        this.copiedBundle2 = -1;
        this.validate();
    }

    private void validate() {
        if (!this.identifyBundles()) {
            this.toggle();
        } else {
            Inventory inventory = this.getPlayerInventory();
            int singleMaps = 0;
            int emptyMapCount = 0;
            for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
                ItemStack stack = inventory.getItem(slotIndex);
                if (stack.getItem() == Items.MAP) {
                    emptyMapCount += stack.getCount();
                } else if (stack.getItem() == Items.FILLED_MAP) {
                    if (stack.getCount() == 1) {
                        singleMaps++;
                    } else if (stack.getCount() > 2) {
                        this.warning("背包中存在数量大于2的地图画, 请先整理背包");
                        this.toggle();
                        return;
                    }
                }
            }
            int needed = this.filledMapCountInBundle(this.bundleToCopy) + singleMaps;
            if (needed == 0) {
                this.warning("没有需要复制的地图画");
                this.toggle();
            } else if (emptyMapCount < needed) {
                this.warning("空地图数量不足, 需要[%s]个, 只有[%s]个", needed, emptyMapCount);
                this.toggle();
            } else if (this.getFirstEmptySlot() == -1) {
                this.warning("背包需要至少1个空位");
                this.toggle();
            } else {
                this.warning("检查完成, 待复制[%s]张地图画", needed);
                if (this.mc.player.containerMenu instanceof InventoryMenu) {
                    this.step = Steps.NEXT;
                } else {
                    HeInvUtils.closeCurScreen();
                    this.delayNext(Steps.NEXT);
                }
            }
        }
    }

    private void checkCopy() {
        ItemStack doubleStack = this.findPlayerStack(stack -> stack.getItem() == Items.FILLED_MAP && stack.getCount() == 2);
        if (!doubleStack.isEmpty()) {
            this.distributeMaps(this.getCurPlayerSlot());
        } else {
            ItemStack singleStack = this.findPlayerStack(stack -> stack.getItem() == Items.FILLED_MAP && stack.getCount() == 1);
            if (!singleStack.isEmpty()) {
                this.step = Steps.USE;
            } else {
                int remaining = this.filledMapCountInBundle(this.bundleToCopy);
                if (remaining <= 0) {
                    this.warning("地图画全部复制完成");
                    this.finish();
                } else {
                    int emptySlot = this.getFirstEmptySlot();
                    if (emptySlot == -1) {
                        this.warning("背包没有空位, 复制中断");
                        this.finish();
                    } else {
                        this.moveOneOut(emptySlot);
                    }
                }
            }
        }
    }

    private void craftCopy() {
        if (this.ensureInventoryScreen()) {
            InventoryMenu playerHandler = this.mc.player.inventoryMenu;
            ItemStack stack = playerHandler.getSlot(0).getItem();
            if (!stack.isEmpty()) {
                InvUtils.shiftClick().slotId(0);
            } else if (playerHandler.getSlot(1).getItem().isEmpty()) {
                ItemStack singleStack = this.findPlayerStack(s -> s.getItem() == Items.FILLED_MAP && s.getCount() == 1);
                if (singleStack.isEmpty()) {
                    this.step = Steps.NEXT;
                    return;
                }
                this.moveToContainerSlot(this.getCurPlayerSlot(), 1);
            } else if (playerHandler.getSlot(2).getItem().isEmpty()) {
                ItemStack emptyMap = this.findPlayerStack(s -> s.getItem() == Items.MAP);
                if (emptyMap.isEmpty()) {
                    this.warning("空地图不足, 复制中断");
                    this.finish();
                    return;
                }
                this.moveToContainerSlot(this.getCurPlayerSlot(), 2);
            }
            this.setDelay();
        }
    }

    private void moveToContainerSlot(int slot, int containerSlotId) {
        int syncId = this.mc.player.containerMenu.containerId;
        this.mc.gameMode.handleContainerInput(syncId, SlotUtils.indexToId(slot), 0, ContainerInput.PICKUP, this.mc.player);
        this.mc.gameMode.handleContainerInput(syncId, containerSlotId, 0, ContainerInput.PICKUP, this.mc.player);
    }

    private void distributeMaps(int slot) {
        if (this.ensureInventoryScreen()) {
            if (this.bundleSize(this.copiedBundle1) < 64 && this.bundleSize(this.copiedBundle2) < 64) {
                int syncId = this.mc.player.containerMenu.containerId;
                int slotId = SlotUtils.indexToId(slot);
                this.mc.gameMode.handleContainerInput(syncId, slotId, 1, ContainerInput.PICKUP, this.mc.player);
                this.mc.gameMode.handleContainerInput(syncId, SlotUtils.indexToId(this.copiedBundle1), 0, ContainerInput.PICKUP, this.mc.player);
                this.mc.gameMode.handleContainerInput(syncId, slotId, 0, ContainerInput.PICKUP, this.mc.player);
                this.mc.gameMode.handleContainerInput(syncId, SlotUtils.indexToId(this.copiedBundle2), 0, ContainerInput.PICKUP, this.mc.player);
                this.setDelay();
            } else {
                this.warning("已复制袋已满, 复制中断");
                this.finish();
            }
        }
    }

    private void moveOneOut(int slot) {
        if (this.ensureInventoryScreen()) {
            HeInvUtils.moveOneFromSlot(SlotUtils.indexToId(this.bundleToCopy), SlotUtils.indexToId(slot));
            this.setDelay();
        }
    }

    private boolean ensureInventoryScreen() {
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (!(this.mc.screen instanceof InventoryScreen)) {
                this.mc.setScreen(new InventoryScreen(this.mc.player));
            }
            return true;
        } else {
            HeInvUtils.closeCurScreen();
            this.setDelay();
            return false;
        }
    }

    private boolean identifyBundles() {
        Inventory inventory = this.getPlayerInventory();
        ArrayList<Integer> bundleSlots = new ArrayList<>();
        for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
            if (inventory.getItem(slotIndex).getItem() instanceof BundleItem) {
                bundleSlots.add(slotIndex);
            }
        }
        if (bundleSlots.size() != 3) {
            this.warning("需要3个收纳袋(1个待复制袋+2个已复制袋), 当前有[%s]个", bundleSlots.size());
            return false;
        }
        int slot1 = bundleSlots.get(0);
        int slot2 = bundleSlots.get(1);
        int slot3 = bundleSlots.get(2);
        Set<Object> set1 = this.bundleSet(inventory.getItem(slot1));
        Set<Object> set2 = this.bundleSet(inventory.getItem(slot2));
        Set<Object> set3 = this.bundleSet(inventory.getItem(slot3));
        int overlap12 = this.intersectionCount(set1, set2);
        int overlap13 = this.intersectionCount(set1, set3);
        int overlap23 = this.intersectionCount(set2, set3);
        if (overlap12 <= 0 && overlap13 <= 0 && overlap23 <= 0) {
            boolean empty1 = set1.isEmpty();
            boolean empty2 = set2.isEmpty();
            boolean empty3 = set3.isEmpty();
            if ((empty1 ? 1 : 0) + (empty2 ? 1 : 0) + (empty3 ? 1 : 0) == 2) {
                if (!empty1) {
                    this.bundleToCopy = slot1;
                    this.copiedBundle1 = slot2;
                    this.copiedBundle2 = slot3;
                } else if (!empty2) {
                    this.bundleToCopy = slot2;
                    this.copiedBundle1 = slot1;
                    this.copiedBundle2 = slot3;
                } else {
                    this.bundleToCopy = slot3;
                    this.copiedBundle1 = slot1;
                    this.copiedBundle2 = slot2;
                }
                return true;
            } else {
                this.warning("无法判断收纳袋的类型, 请确保2个已复制袋中有相同的地图画");
                return false;
            }
        } else {
            if (overlap12 >= overlap13 && overlap12 >= overlap23) {
                this.copiedBundle1 = slot1;
                this.copiedBundle2 = slot2;
                this.bundleToCopy = slot3;
            } else if (overlap13 >= overlap23) {
                this.copiedBundle1 = slot1;
                this.copiedBundle2 = slot3;
                this.bundleToCopy = slot2;
            } else {
                this.copiedBundle1 = slot2;
                this.copiedBundle2 = slot3;
                this.bundleToCopy = slot1;
            }
            return true;
        }
    }

    private Set<Object> bundleSet(ItemStack stack) {
        HashSet<Object> elements = new HashSet<>();
        BundleContents component = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (component != null) {
            for (ItemStack content : component.itemCopyStream().toList()) {
                elements.add(content.getItem() == Items.FILLED_MAP ? content.get(DataComponents.MAP_ID) : content.getItem());
            }
        }
        return elements;
    }

    private int intersectionCount(Set<Object> values, Set<Object> otherValues) {
        int count = 0;
        for (Object value : values) {
            if (otherValues.contains(value)) {
                count++;
            }
        }
        return count;
    }

    private int filledMapCountInBundle(int slot) {
        BundleContents component = this.getItemStack(slot).get(DataComponents.BUNDLE_CONTENTS);
        if (component == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack content : component.itemCopyStream().toList()) {
            if (content.getItem() == Items.FILLED_MAP) {
                count += content.getCount();
            }
        }
        return count;
    }

    private int bundleSize(int slot) {
        BundleContents component = this.getItemStack(slot).get(DataComponents.BUNDLE_CONTENTS);
        if (component == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack content : component.itemCopyStream().toList()) {
            count += content.getCount();
        }
        return count;
    }

    private void finish() {
        HeInvUtils.closeCurScreen();
        if (this.mc.screen != null) {
            this.mc.screen.onClose();
            this.mc.setScreen(null);
        }
        this.toggle();
    }

    private static String getName(ItemStack stack) {
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        return customName == null ? Names.get(stack) : customName.getString();
    }
}
