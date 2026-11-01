package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.collection.DefaultedList;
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

public class HeInvUtils {
   public static final MinecraftClient mc = MinecraftClient.getInstance();
   public static final int MAX_SLOT = 36;
   private static boolean sprintingStopped = false;

   public HeInvUtils() {
   }

   public static void closeCurScreen() {
      if (!(mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         sendCloseScreenPacket();
         mc.player.closeHandledScreen();
      }
   }

   public static Map<ItemBo, Integer> countItems(Set<Integer> excludeSlots, Set<ItemBo> filter) {
      PlayerInventory var2 = mc.player.getInventory();
      Map<ItemBo, Integer> var3 = new HashMap<>();

      for (int var4 = 0; var4 < 36; var4++) {
         if (!excludeSlots.contains(var4)) {
            ItemStack var5 = var2.getStack(var4);
            ItemBo var6 = new ItemBo(var5);
            if (filter == null || filter.contains(var6)) {
               var3.merge(var6, var5.getCount(), Integer::sum);
            }
         }
      }

      return var3;
   }

   public static List<ItemStack> findAndMargeShulkerBox() {
      List<ItemStack> var0 = mc.player
         .currentScreenHandler
         .slots
         .stream()
         .<ItemStack>map(Slot::getStack)
         .filter(Objects::nonNull)
         .filter(var0x -> HeItemUtils.isShulkerBox(var0x.getItem()))
         .toList();
      Map<String, ItemStack> var1 = new LinkedHashMap<>();

      for (ItemStack var3 : var0) {
         ComponentMap var4 = var3.getComponents();
         ContainerComponentAccessor var5 = (ContainerComponentAccessor)(Object)var4.get(DataComponentTypes.CONTAINER);
         DefaultedList var6 = var5.meteor$getStacks();
         String var7 = var6.toString();
         if (var1.containsKey(var7)) {
            ItemStack var8 = (ItemStack)var1.get(var7);
            var8.setCount(var8.getCount() + 1);
         } else {
            var1.put(var7, var3.copy());
         }
      }

      List<ItemStack> var9 = new ArrayList<>(var1.values());
      var9.sort((var0x, var1x) -> Integer.compare(var1x.getCount(), var0x.getCount()));
      return var9;
   }

   public static int findBookSlot(RegistryKey<Enchantment> enchantment) {
      PlayerInventory var1 = mc.player.getInventory();

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = var1.getStack(var2);
         if (var3 != null && var3.getItem() == Items.ENCHANTED_BOOK) {
            Set var4 = EnchantmentUtils.getEnchantment(var3);
            if (var4.contains(enchantment)) {
               return var2;
            }
         }
      }

      return -1;
   }

   public static int findBookSlot(Set<RegistryKey<Enchantment>> var0) {
      PlayerInventory var1 = mc.player.getInventory();

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = var1.getStack(var2);
         if (var3 != null && var3.getItem() == Items.ENCHANTED_BOOK) {
            Set var4 = EnchantmentUtils.getEnchantment(var3);
            boolean var5 = true;

            for (RegistryKey var7 : var0) {
               if (!var4.contains(var7)) {
                  var5 = false;
                  break;
               }
            }

            if (var5) {
               return var2;
            }
         }
      }

      return -1;
   }

   public static int findItemSlot(Item item) {
      if (item == Items.AIR) {
         return -1;
      }

      for (int var1 = 0; var1 < 45; var1++) {
         Item var2 = mc.player.getInventory().getStack(var1).getItem();
         if (var2 == item) {
            return var1;
         }
      }

      return -1;
   }

   public static boolean isInHotbar(Item item) {
      return findItemSlot(item) != -1;
   }

   public static void stopSprinting() {
      if (!sprintingStopped && mc.player.isSprinting()) {
         mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
         sprintingStopped = true;
      }
   }

   public static void startSprinting() {
      if (sprintingStopped) {
         mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
         sprintingStopped = false;
      }
   }

   public static void swapTo(int slot) {
      if (!isSelectedSlot(slot)) {
         swapToSelectedSlot(slot);
      }
   }

   public static void swapTo(Item item) {
      int var1 = findItemSlot(item);
      swapTo(var1);
   }

   public static void swap(int fromSlot, int toSlot) {
      if (isHotbar(fromSlot)) {
         setSelectedSlot(fromSlot);
      } else {
         ItemStack var2 = mc.player.getInventory().getStack(fromSlot);
         boolean var3 = !var2.isEmpty();
         InvUtils.move().from(fromSlot).to(toSlot);
         if (var3) {
            InvUtils.click().to(fromSlot);
         }
      }
   }

   public static void withItemInHand(int slot, Runnable action) {
      swapTo(slot);
      action.run();
      swapTo(slot);
      sendCloseScreenPacket();
   }

   public static void swapToIfNotHotbar(int slot) {
      if (!isSelectedSlot(slot)) {
         setSelectedSlot(slot);
      }
   }

   public static void swapMainHand(int slot) {
      if (!isSelectedSlot(slot) && !isHotbar(slot)) {
         swapToSelectedSlot(slot);
      }
   }

   public static void sendCloseScreenPacket() {
      mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(mc.player.currentScreenHandler.syncId));
   }

   private static void swapToSelectedSlot(int slot) {
      int var1 = SlotUtils.indexToId(slot);
      stopSprinting();
      int var2 = mc.player.getInventory().getSelectedSlot();
      mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, var1, var2, SlotActionType.SWAP, MeteorClient.mc.player);
      startSprinting();
   }

   private static void setSelectedSlot(int slot) {
      mc.player.getInventory().setSelectedSlot(slot);
      mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
   }

   public static void moveOneFromIndex(int fromIndex, int toSlotId) {
      int var2 = SlotUtils.indexToId(fromIndex);
      moveOneFromSlot(var2, toSlotId);
   }

   public static void moveHalfFromIndex(int fromIndex, int toSlotId) {
      int var2 = SlotUtils.indexToId(fromIndex);
      moveHalfFromSlot(var2, toSlotId);
   }

   public static void moveOneFromSlot(int fromSlotId, int toSlotId) {
      int var2 = mc.player.currentScreenHandler.syncId;
      mc.interactionManager.clickSlot(var2, fromSlotId, 0, SlotActionType.PICKUP, mc.player);
      mc.interactionManager.clickSlot(var2, toSlotId, 1, SlotActionType.PICKUP, mc.player);
      mc.interactionManager.clickSlot(var2, fromSlotId, 0, SlotActionType.PICKUP, mc.player);
   }

   public static void moveHalfFromSlot(int fromSlotId, int toSlotId) {
      int var2 = mc.player.currentScreenHandler.syncId;
      mc.interactionManager.clickSlot(var2, fromSlotId, 1, SlotActionType.PICKUP, mc.player);
      mc.interactionManager.clickSlot(var2, toSlotId, 0, SlotActionType.PICKUP, mc.player);
   }

   public static boolean isKitInMainHand() {
      return InvUtils.testInMainHand(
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
