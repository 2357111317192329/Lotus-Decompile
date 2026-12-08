package com.xiaohe66.mc.meteor.lotus.util;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.mixin.ContainerComponentAccessor;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.collection.DefaultedList;

public class HeInvUtils {
    public static final MinecraftClient mc = MinecraftClient.getInstance();

    public static final int MAX_SLOT = 36;

    public static void closeCurScreen() {
        if (!(mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
            sendCloseScreenPacket();
            mc.player.closeHandledScreen();
        }
    }

    public static Map<ItemBo, Integer> countItems(Set<Integer> excludeSlots, Set<ItemBo> filter) {
        PlayerInventory inventory = mc.player.getInventory();
        HashMap<ItemBo, Integer> numberByItemBo = new HashMap<>();

        for (int slotIndex = 0; slotIndex < MAX_SLOT; slotIndex++) {
            if (!excludeSlots.contains(slotIndex)) {
                ItemStack stack = inventory.getStack(slotIndex);
                ItemBo itemBo = new ItemBo(stack);

                if (filter == null || filter.contains(itemBo)) {
                    numberByItemBo.merge(itemBo, stack.getCount(), Integer::sum);
                }
            }
        }

        return numberByItemBo;
    }

    public static List<ItemStack> findAndMargeShulkerBox() {
        List<ItemStack> stacks = mc.player
                .currentScreenHandler
                .slots
                .stream()
                .<ItemStack>map(Slot::getStack)
                .filter(Objects::nonNull)
                .filter(value -> HeItemUtils.isShulkerBox(value.getItem()))
                .toList();
        LinkedHashMap<String, ItemStack> stackByText = new LinkedHashMap<>();

        for (ItemStack stack : stacks) {
            ComponentMap componentMap = stack.getComponents();
            ContainerComponentAccessor containerComponentAccessor = (ContainerComponentAccessor) (Object) componentMap.get(DataComponentTypes.CONTAINER);
            DefaultedList<ItemStack> itemStacks = containerComponentAccessor.meteor$getStacks();
            String text = itemStacks.toString();

            if (stackByText.containsKey(text)) {
                ItemStack stack2 = stackByText.get(text);
                stack2.setCount(stack2.getCount() + 1);
            } else {
                stackByText.put(text, stack.copy());
            }
        }

        ArrayList<ItemStack> stacks2 = new ArrayList<>(stackByText.values());
        stacks2.sort((value2, value3) -> Integer.compare(value3.getCount(), value2.getCount()));
        return stacks2;
    }

    public static int findBookSlot(RegistryKey<Enchantment> enchantment) {
        PlayerInventory inventory = mc.player.getInventory();

        for (int slotIndex = 0; slotIndex < MAX_SLOT; slotIndex++) {
            ItemStack stack = inventory.getStack(slotIndex);

            if (stack != null && stack.getItem() == Items.ENCHANTED_BOOK) {
                Set<RegistryKey<Enchantment>> elements = EnchantmentUtils.getEnchantment(stack);

                if (elements.contains(enchantment)) {
                    return slotIndex;
                }
            }
        }

        return -1;
    }

    public static int findBookSlot(Set<RegistryKey<Enchantment>> enchantmentSet) {
        PlayerInventory inventory = mc.player.getInventory();

        for (int slotIndex = 0; slotIndex < MAX_SLOT; slotIndex++) {
            ItemStack stack = inventory.getStack(slotIndex);

            if (stack != null && stack.getItem() == Items.ENCHANTED_BOOK) {
                Set<RegistryKey<Enchantment>> elements = EnchantmentUtils.getEnchantment(stack);
                boolean exist = true;

                for (RegistryKey<Enchantment> enchantment : enchantmentSet) {
                    if (!elements.contains(enchantment)) {
                        exist = false;
                        break;
                    }
                }

                if (exist) {
                    return slotIndex;
                }
            }
        }

        return -1;
    }

    public static int findItemSlot(Item item) {
        if (item == Items.AIR) {
            return -1;
        } else {
            for (int slotIndex = 0; slotIndex < 45; slotIndex++) {
                Item slotItem = mc.player.getInventory().getStack(slotIndex).getItem();

                if (slotItem == item) {
                    return slotIndex;
                }
            }

            return -1;
        }
    }

    public static boolean hasItem(Item item) {
        return findItemSlot(item) != -1;
    }

    public static void swapTo(int slot) {
        if (!isSelectedSlot(slot)) {
            swapToSelectedSlot(slot);
        }
    }

    public static void swapItemToSelectedSlot(Item item) {
        int slot = findItemSlot(item);
        swapTo(slot);
    }

    public static void swapMainHand(int slot, int mainSlot) {
        if (isHotbar(slot)) {
            swapHotbar(slot);
        } else {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            boolean empty = !stack.isEmpty();
            InvUtils.move().from(slot).to(mainSlot);

            if (empty) {
                InvUtils.click().to(slot);
            }
        }
    }

    public static void withItemInHand(int slot, Runnable action) {
        if (isSelectedSlot(slot)) {
            action.run();
        } else if (isHotbar(slot)) {
            swapHotbar(slot);
            action.run();
        } else if (mc.player.getMainHandStack().isEmpty()) {
            swapToSelectedSlot(slot);
            action.run();
        } else {
            int emptySlot = findEmptyHotbarSlot();

            if (emptySlot >= 0) {
                swapHotbar(emptySlot);
                swapToSelectedSlot(slot);
                action.run();
            } else {
                swapToSelectedSlot(slot);
                action.run();
                swapToSelectedSlot(slot);
            }
        }

        sendCloseScreenPacket();
    }

    public static int findEmptyHotbarSlot() {
        PlayerInventory inventory = mc.player.getInventory();

        for (int slotIndex = 0; slotIndex <= 8; slotIndex++) {
            if (inventory.getStack(slotIndex).isEmpty()) {
                return slotIndex;
            }
        }

        return -1;
    }

    public static void selectHotbar(int slot) {
        if (!isSelectedSlot(slot)) {
            swapHotbar(slot);
        }
    }

    public static void sendCloseScreenPacket() {
        mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.currentScreenHandler.syncId));
    }

    private static void swapToSelectedSlot(int slot) {
        int id = SlotUtils.indexToId(slot);
        int selectedSlot = mc.player.getInventory().getSelectedSlot();
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, id, selectedSlot, SlotActionType.SWAP, MeteorClient.mc.player);
    }

    private static void swapHotbar(int slot) {
        InvUtils.swap(slot, false);
    }

    public static void moveOneFromIndex(int slot, int target) {
        int id = SlotUtils.indexToId(slot);
        moveOneFromSlot(id, target);
    }

    public static void moveHalfFromIndex(int slot, int target) {
        int id = SlotUtils.indexToId(slot);
        moveHalfFromSlot(id, target);
    }

    public static void moveOneFromSlot(int slot, int target) {
        int syncId = mc.player.currentScreenHandler.syncId;
        mc.interactionManager.clickSlot(syncId, slot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(syncId, target, 1, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    public static void moveHalfFromSlot(int slot, int target) {
        int syncId = mc.player.currentScreenHandler.syncId;
        mc.interactionManager.clickSlot(syncId, slot, 1, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(syncId, target, 0, SlotActionType.PICKUP, mc.player);
    }

    public static boolean isKitInMainHand() {
        return InvUtils.testInMainHand(
                new Item[]{
                        Items.SHULKER_BOX,
                        Items.WHITE_SHULKER_BOX,
                        Items.ORANGE_SHULKER_BOX,
                        Items.MAGENTA_SHULKER_BOX,
                        Items.LIGHT_BLUE_SHULKER_BOX,
                        Items.YELLOW_SHULKER_BOX,
                        Items.LIME_SHULKER_BOX,
                        Items.PINK_SHULKER_BOX,
                        Items.GRAY_SHULKER_BOX,
                        Items.LIGHT_GRAY_SHULKER_BOX,
                        Items.CYAN_SHULKER_BOX,
                        Items.PURPLE_SHULKER_BOX,
                        Items.BLUE_SHULKER_BOX,
                        Items.BROWN_SHULKER_BOX,
                        Items.GREEN_SHULKER_BOX,
                        Items.RED_SHULKER_BOX,
                        Items.BLACK_SHULKER_BOX
                }
        );
    }

    public static int getMainSlot() {
        return mc.player.getInventory().getSelectedSlot();
    }

    public static int getScreenMainSize() {
        return mc.player.currentScreenHandler instanceof PlayerScreenHandler
                ? mc.player.currentScreenHandler.slots.size() - getPlayerMainSize() - 1
                : mc.player.currentScreenHandler.slots.size() - getPlayerMainSize();
    }

    public static int getPlayerMainSize() {
        return mc.player.getInventory().getMainStacks().size();
    }

    public static boolean isSelectedSlot(int slot) {
        return mc.player.getInventory().getSelectedSlot() == slot;
    }

    public static boolean isHotbar(int slot) {
        return slot >= 0 && slot <= 8;
    }
}
