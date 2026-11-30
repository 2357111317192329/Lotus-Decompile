package com.xiaohe66.mc.meteor.lotus;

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
   public static final MinecraftClient client = MinecraftClient.getInstance();
   public static final int b = 36;

   public static void a() {
      if (!(client.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         d();
         client.player.closeHandledScreen();
      }
   }

   public static Map<ItemBo, Integer> a(Set<Integer> numbers, Set<ItemBo> itemBoSet) {
      PlayerInventory inventory = client.player.getInventory();
      HashMap<ItemBo, Integer> numberByItemBo = new HashMap<>();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         if (!numbers.contains(slotIndex)) {
            ItemStack stack = inventory.getStack(slotIndex);
            ItemBo itemBo = new ItemBo(stack);
            if (itemBoSet == null || itemBoSet.contains(itemBo)) {
               numberByItemBo.merge(itemBo, stack.getCount(), Integer::sum);
            }
         }
      }

      return numberByItemBo;
   }

   public static List<ItemStack> b() {
      List<ItemStack> stacks = client.player
         .currentScreenHandler
         .slots
         .stream()
         .<ItemStack>map(Slot::getStack)
         .filter(Objects::nonNull)
         .filter(value -> HeItemUtils.a(value.getItem()))
         .toList();
      LinkedHashMap<String, ItemStack> stackByText = new LinkedHashMap<>();

      for (ItemStack stack : stacks) {
         ComponentMap componentMap = stack.getComponents();
         ContainerComponentAccessor containerComponentAccessor = (ContainerComponentAccessor)(Object)componentMap.get(DataComponentTypes.CONTAINER);
         DefaultedList defaultedList = containerComponentAccessor.meteor$getStacks();
         String text = defaultedList.toString();
         if (stackByText.containsKey(text)) {
            ItemStack stack2 = (ItemStack)stackByText.get(text);
            stack2.setCount(stack2.getCount() + 1);
         } else {
            stackByText.put(text, stack.copy());
         }
      }

      ArrayList<ItemStack> stacks2 = new ArrayList<>(stackByText.values());
      stacks2.sort((value2, value3) -> Integer.compare(value3.getCount(), value2.getCount()));
      return stacks2;
   }

   public static int a(RegistryKey<Enchantment> registryKey) {
      PlayerInventory inventory = client.player.getInventory();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         ItemStack stack = inventory.getStack(slotIndex);
         if (stack != null && stack.getItem() == Items.ENCHANTED_BOOK) {
            Set elements = EnchantmentUtils.a(stack);
            if (elements.contains(registryKey)) {
               return slotIndex;
            }
         }
      }

      return -1;
   }

   public static int a(Set<RegistryKey<Enchantment>> registryKeySet) {
      PlayerInventory inventory = client.player.getInventory();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         ItemStack stack = inventory.getStack(slotIndex);
         if (stack != null && stack.getItem() == Items.ENCHANTED_BOOK) {
            Set elements = EnchantmentUtils.a(stack);
            boolean condition = true;

            for (RegistryKey registryKey : registryKeySet) {
               if (!elements.contains(registryKey)) {
                  condition = false;
                  break;
               }
            }

            if (condition) {
               return slotIndex;
            }
         }
      }

      return -1;
   }

   public static int a(Item item) {
      if (item == Items.AIR) {
         return -1;
      } else {
         for (int slotIndex = 0; slotIndex < 45; slotIndex++) {
            Item item2 = client.player.getInventory().getStack(slotIndex).getItem();
            if (item2 == item) {
               return slotIndex;
            }
         }

         return -1;
      }
   }

   public static boolean b(Item item) {
      return a(item) != -1;
   }

   public static void a(int number) {
      if (!c(number)) {
         e(number);
      }
   }

   public static void c(Item item) {
      int number = a(item);
      a(number);
   }

   public static void a(int slotIndex, int number) {
      if (d(slotIndex)) {
         f(slotIndex);
      } else {
         ItemStack stack = client.player.getInventory().getStack(slotIndex);
         boolean empty = !stack.isEmpty();
         InvUtils.move().from(slotIndex).to(number);
         if (empty) {
            InvUtils.click().to(slotIndex);
         }
      }
   }

   public static void a(int number, Runnable action) {
      if (c(number)) {
         action.run();
      } else if (d(number)) {
         f(number);
         action.run();
      } else if (client.player.getMainHandStack().isEmpty()) {
         e(number);
         action.run();
      } else {
         int number2 = c();
         if (number2 >= 0) {
            f(number2);
            e(number);
            action.run();
         } else {
            e(number);
            action.run();
            e(number);
         }
      }

      d();
   }

   public static int c() {
      PlayerInventory inventory = client.player.getInventory();

      for (int slotIndex = 0; slotIndex <= 8; slotIndex++) {
         if (inventory.getStack(slotIndex).isEmpty()) {
            return slotIndex;
         }
      }

      return -1;
   }

   public static void b(int number) {
      if (!c(number)) {
         f(number);
      }
   }

   public static void d() {
      client.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(client.player.currentScreenHandler.syncId));
   }

   private static void e(int slotIndex) {
      int number = SlotUtils.indexToId(slotIndex);
      int selectedSlot = client.player.getInventory().getSelectedSlot();
      client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, number, selectedSlot, SlotActionType.SWAP, MeteorClient.mc.player);
   }

   private static void f(int number) {
      InvUtils.swap(number, false);
   }

   public static void b(int slotIndex, int number) {
      int number2 = SlotUtils.indexToId(slotIndex);
      d(number2, number);
   }

   public static void c(int slotIndex, int number) {
      int number2 = SlotUtils.indexToId(slotIndex);
      e(number2, number);
   }

   public static void d(int number, int number2) {
      int number3 = client.player.currentScreenHandler.syncId;
      client.interactionManager.clickSlot(number3, number, 0, SlotActionType.PICKUP, client.player);
      client.interactionManager.clickSlot(number3, number2, 1, SlotActionType.PICKUP, client.player);
      client.interactionManager.clickSlot(number3, number, 0, SlotActionType.PICKUP, client.player);
   }

   public static void e(int number, int number2) {
      int number3 = client.player.currentScreenHandler.syncId;
      client.interactionManager.clickSlot(number3, number, 1, SlotActionType.PICKUP, client.player);
      client.interactionManager.clickSlot(number3, number2, 0, SlotActionType.PICKUP, client.player);
   }

   public static boolean e() {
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

   public static int f() {
      return client.player.getInventory().getSelectedSlot();
   }

   public static int g() {
      return client.player.currentScreenHandler instanceof PlayerScreenHandler
         ? client.player.currentScreenHandler.slots.size() - h() - 1
         : client.player.currentScreenHandler.slots.size() - h();
   }

   public static int h() {
      return client.player.getInventory().getMainStacks().size();
   }

   public static boolean c(int number) {
      return client.player.getInventory().getSelectedSlot() == number;
   }

   public static boolean d(int number) {
      return number >= 0 && number <= 8;
   }
}
