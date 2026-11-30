package com.xiaohe66.mc.meteor.lotus;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.ItemListSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.recipebook.RecipeResultCollection;
import net.minecraft.client.gui.screen.recipebook.RecipeResultCollection.RecipeFilterMode;
import net.minecraft.client.recipebook.ClientRecipeBook;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.recipe.NetworkRecipeId;
import net.minecraft.recipe.RecipeDisplayEntry;
import net.minecraft.recipe.display.RecipeDisplay;
import net.minecraft.recipe.display.SlotDisplayContexts;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoCrafting extends BaseModule {
   private static final Logger LOGGER = LoggerFactory.getLogger(AutoCrafting.class);
   private static final Map<Item, Item> itemByItem;
   private final Setting<List<Item>> craftItems = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("合成物品")).description("需要合成的物品")).defaultValue(List.of())).build());
   private final Setting<Keybind> craftKey = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                     .name("合成键"))
                  .description("合成键"))
               .defaultValue(Keybind.fromKey(67)))
            .action(() -> this.a(false))
            .build()
      );
   private final Setting<Keybind> dropCraftedItemsKey = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                     .name("丢出合成键"))
                  .description("丢出合成键"))
               .defaultValue(Keybind.fromKey(86)))
            .action(() -> this.a(true))
            .build()
      );
   private final Setting<AutoCraftingAmountMode> craftingAmountMode = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("烟花速度"))
                  .description("合成烟花时使用的火药数量（决定飞行速度）"))
               .defaultValue(AutoCraftingAmountMode.c))
            .build()
      );
   private final Setting<Boolean> closeScreen = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("关闭界面"))
                  .description("在合成完毕后关闭界面"))
               .defaultValue(true))
            .build()
      );
   private static final long h = 1000L;
   private Item item;
   private boolean l;
   private boolean m;
   private boolean n;
   private long o;
   private int p;
   private Item item2;
   private Item item3;
   private Item item4;
   private ArmorTrim armorTrim;

   public AutoCrafting() {
      super("S自动合成", "必须在工作台或锻造台使用。工作台可自动识别配方或手动选择合成物品；锻造台可识别已放置的配方并循环合成。", 3);
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.d()) {
         if (this.l) {
            if (this.mc.player.currentScreenHandler instanceof CraftingScreenHandler craftingScreenHandler) {
               if (((List)this.craftItems.get()).isEmpty()) {
                  return;
               }

               this.a(craftingScreenHandler);
            } else if (this.mc.player.currentScreenHandler instanceof SmithingScreenHandler smithingScreenHandler) {
               if (this.item2 == null && this.item3 == null && this.item4 == null) {
                  this.b();
                  return;
               }

               this.a(smithingScreenHandler);
            } else {
               this.b();
            }
         }
      }
   }

   private void a(CraftingScreenHandler craftingScreenHandler) {
      if (this.item == Items.FIREWORK_ROCKET) {
         this.c(craftingScreenHandler);
      } else if (HeItemUtils.a(this.item)) {
         this.b(craftingScreenHandler);
      } else {
         Map lookup = this.c();
         if (lookup.containsKey(this.item)) {
            NetworkRecipeId networkRecipeId = (NetworkRecipeId)lookup.get(this.item);
            this.mc.interactionManager.clickRecipe(craftingScreenHandler.syncId, networkRecipeId, true);
            SlotActionType slotActionType = this.m ? SlotActionType.THROW : SlotActionType.QUICK_MOVE;
            this.mc.interactionManager.clickSlot(craftingScreenHandler.syncId, 0, 1, slotActionType, this.mc.player);
            this.l();
         } else {
            this.b();
         }
      }
   }

   private void a(SmithingScreenHandler smithingScreenHandler) {
      ItemStack stack = smithingScreenHandler.getSlot(3).getStack();
      if (!stack.isEmpty()) {
         ArmorTrim armorTrim2 = (ArmorTrim)stack.get(DataComponentTypes.TRIM);
         if (armorTrim2 != null) {
            this.armorTrim = armorTrim2;
         }

         if (this.m) {
            InvUtils.drop().slotId(3);
         } else {
            InvUtils.shiftClick().slotId(3);
         }
      } else if (smithingScreenHandler.getSlot(0).getStack().isEmpty() && this.item2 != null && this.item2 != Items.AIR) {
         ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == this.item2);
         if (stack2.isEmpty()) {
            this.b();
            return;
         }

         InvUtils.shiftClick().slot(this.t());
      } else if (smithingScreenHandler.getSlot(1).getStack().isEmpty() && this.item3 != null && this.item3 != Items.AIR) {
         ItemStack stack3 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> {
            if (value2.getItem() != this.item3) {
               return false;
            } else if (this.armorTrim != null) {
               ArmorTrim armorTrim3 = (ArmorTrim)value2.get(DataComponentTypes.TRIM);
               return !this.armorTrim.equals(armorTrim3);
            } else {
               return true;
            }
         });
         if (stack3.isEmpty()) {
            this.b();
            return;
         }

         InvUtils.shiftClick().slot(this.t());
      } else if (smithingScreenHandler.getSlot(2).getStack().isEmpty() && this.item4 != null && this.item4 != Items.AIR) {
         ItemStack stack4 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value3 -> value3.getItem() == this.item4);
         if (stack4.isEmpty()) {
            this.b();
            return;
         }

         InvUtils.shiftClick().slot(this.t());
      }

      this.l();
   }

   private void b(CraftingScreenHandler craftingScreenHandler) {
      ItemStack stack = craftingScreenHandler.getOutputSlot().getStack();
      if (stack.getItem() == this.item) {
         this.n = false;
         if (this.m) {
            InvUtils.drop().slotId(0);
         } else {
            InvUtils.shiftClick().slotId(0);
         }

         this.l();
      } else {
         Item item5 = itemByItem.get(this.item);
         boolean condition = true;
         boolean condition2 = true;

         for (int slotIndex = 1; slotIndex <= 9; slotIndex++) {
            Item item6 = craftingScreenHandler.getSlot(slotIndex).getStack().getItem();
            if (HeItemUtils.a(item6)) {
               condition = false;
            }

            if (item6 == item5) {
               condition2 = false;
            }
         }

         if (condition) {
            if (this.n) {
               if (System.currentTimeMillis() - this.o < 1000L) {
                  this.l();
                  return;
               }

               this.n = false;
            }

            ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> HeItemUtils.a(value.getItem()) && value.getItem() != this.item);
            if (stack2.isEmpty()) {
               this.b();
            } else {
               InvUtils.shiftClick().slot(this.t());
               this.n = true;
               this.o = System.currentTimeMillis();
               this.l();
            }
         } else if (condition2) {
            this.n = false;
            ItemStack stack3 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == item5);
            if (stack3.isEmpty()) {
               this.b();
            } else {
               InvUtils.shiftClick().slot(this.t());
               this.l();
            }
         } else {
            this.l();
         }
      }
   }

   private int a(ItemStack stack) {
      if (stack.getItem() != Items.FIREWORK_ROCKET) {
         return -1;
      } else {
         FireworksComponent fireworksComponent = (FireworksComponent)stack.get(DataComponentTypes.FIREWORKS);
         return fireworksComponent == null ? -1 : fireworksComponent.flightDuration();
      }
   }

   private void c(CraftingScreenHandler craftingScreenHandler) {
      ItemStack stack = craftingScreenHandler.getOutputSlot().getStack();
      if (stack.getItem() == Items.FIREWORK_ROCKET) {
         int number = this.a(stack);
         if (number == this.p) {
            if (this.m) {
               InvUtils.drop().slotId(0);
            } else {
               InvUtils.shiftClick().slotId(0);
            }

            this.l();
            return;
         }
      }

      int index = 0;
      int index2 = 0;

      for (int slotIndex = 1; slotIndex <= 9; slotIndex++) {
         ItemStack stack2 = craftingScreenHandler.getSlot(slotIndex).getStack();
         if (stack2.getItem() == Items.PAPER) {
            index++;
         } else if (stack2.getItem() == Items.GUNPOWDER) {
            index2++;
         } else if (!stack2.isEmpty()) {
            this.warning("工作台上存在错误的材料", new Object[0]);
            this.b();
            return;
         }
      }

      if (index <= 0) {
         ItemStack stack3 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.PAPER);
         if (stack3.isEmpty()) {
            this.b();
         } else {
            InvUtils.shiftClick().slot(this.t());
            this.l();
         }
      } else if (index2 > this.p) {
         for (int slotIndex2 = 1; slotIndex2 <= 9; slotIndex2++) {
            if (craftingScreenHandler.getSlot(slotIndex2).getStack().getItem() == Items.GUNPOWDER) {
               InvUtils.shiftClick().slotId(slotIndex2);
               this.l();
               return;
            }
         }
      } else if (index2 < this.p) {
         ItemStack stack4 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == Items.GUNPOWDER);
         if (stack4.isEmpty()) {
            this.b();
         } else {
            InvUtils.shiftClick().slot(this.t());
            this.l();
         }
      } else {
         this.l();
      }
   }

   private void a(boolean condition) {
      if (this.h()) {
         if (this.mc.player.currentScreenHandler instanceof CraftingScreenHandler craftingScreenHandler) {
            if (!condition) {
               FindItemResult findResult = InvUtils.find(ItemStack::isEmpty, 0, 35);
               if (!findResult.found()) {
                  this.info("需要至少留一个空位", new Object[0]);
                  return;
               }
            }

            Item item5 = Items.AIR;
            Slot slot = craftingScreenHandler.getOutputSlot();
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty()) {
               if (!((List)this.craftItems.get()).contains(stack.getItem())) {
                  ((List)this.craftItems.get()).add(stack.getItem());
               }

               item5 = stack.getItem();
            }

            if (item5 == Items.AIR) {
               Map<Item, NetworkRecipeId> networkRecipeIdByItem = this.c();

               for (Entry entry : networkRecipeIdByItem.entrySet()) {
                  Item key = (Item)entry.getKey();
                  if (((List)this.craftItems.get()).contains(key)) {
                     item5 = key;
                     if (itemByItem.containsKey(key)) {
                        break;
                     }
                  }
               }
            }

            if (item5 == Items.AIR) {
               return;
            }

            if (item5 == Items.FIREWORK_ROCKET) {
               this.p = ((AutoCraftingAmountMode)this.craftingAmountMode.get()).a();
            }

            this.item = item5;
            this.l = true;
            this.m = condition;
            this.n = false;
            this.info("合成物品: " + Names.get(item5), new Object[0]);
         } else if (this.mc.player.currentScreenHandler instanceof SmithingScreenHandler smithingScreenHandler) {
            if (!condition) {
               FindItemResult findResult2 = InvUtils.find(ItemStack::isEmpty, 0, 35);
               if (!findResult2.found()) {
                  this.info("需要至少留一个空位", new Object[0]);
                  return;
               }
            }

            ItemStack stack2 = smithingScreenHandler.getSlot(0).getStack();
            ItemStack stack3 = smithingScreenHandler.getSlot(1).getStack();
            ItemStack stack4 = smithingScreenHandler.getSlot(2).getStack();
            ItemStack stack5 = smithingScreenHandler.getSlot(3).getStack();
            if (stack5.isEmpty() && (stack2.isEmpty() || stack3.isEmpty() || stack4.isEmpty())) {
               return;
            }

            if (!stack5.isEmpty()) {
               this.armorTrim = (ArmorTrim)stack5.get(DataComponentTypes.TRIM);
            }

            this.item2 = stack2.isEmpty() ? null : stack2.getItem();
            this.item3 = stack3.isEmpty() ? null : stack3.getItem();
            this.item4 = stack4.isEmpty() ? null : stack4.getItem();
            this.item = stack5.isEmpty() ? Items.AIR : stack5.getItem();
            this.l = true;
            this.m = condition;
            this.n = false;
            this.info("锻造台合成: " + (this.item == Items.AIR ? "已识别配方" : Names.get(this.item)), new Object[0]);
         } else {
            this.l = false;
         }
      }
   }

   private void a() {
      if ((Boolean)this.closeScreen.get()) {
         HeInvUtils.a();
      }
   }

   private void b() {
      this.info("合成结束", new Object[0]);
      this.l = false;
      this.item2 = null;
      this.item3 = null;
      this.item4 = null;
      this.armorTrim = null;
      this.a();
   }

   private Map<Item, NetworkRecipeId> c() {
      HashMap lookup = new HashMap();
      ClientRecipeBook clientRecipeBook = this.mc.player.getRecipeBook();

      for (RecipeResultCollection recipeResultCollection : clientRecipeBook.getOrderedResults()) {
         for (RecipeDisplayEntry recipeDisplayEntry : recipeResultCollection.filter(RecipeFilterMode.CRAFTABLE)) {
            RecipeDisplay recipeDisplay = recipeDisplayEntry.display();

            for (ItemStack stack : recipeDisplay.result().getStacks(SlotDisplayContexts.createParameters(this.mc.world))) {
               Item item5 = stack.getItem();
               if (((List)this.craftItems.get()).contains(item5)) {
                  lookup.put(item5, recipeDisplayEntry.id());
               }
            }
         }
      }

      return lookup;
   }

   static {
      HashMap lookup = new HashMap();
      lookup.put(Items.WHITE_SHULKER_BOX, Items.WHITE_DYE);
      lookup.put(Items.ORANGE_SHULKER_BOX, Items.ORANGE_DYE);
      lookup.put(Items.MAGENTA_SHULKER_BOX, Items.MAGENTA_DYE);
      lookup.put(Items.LIGHT_BLUE_SHULKER_BOX, Items.LIGHT_BLUE_DYE);
      lookup.put(Items.YELLOW_SHULKER_BOX, Items.YELLOW_DYE);
      lookup.put(Items.LIME_SHULKER_BOX, Items.LIME_DYE);
      lookup.put(Items.PINK_SHULKER_BOX, Items.PINK_DYE);
      lookup.put(Items.GRAY_SHULKER_BOX, Items.GRAY_DYE);
      lookup.put(Items.LIGHT_GRAY_SHULKER_BOX, Items.LIGHT_GRAY_DYE);
      lookup.put(Items.CYAN_SHULKER_BOX, Items.CYAN_DYE);
      lookup.put(Items.PURPLE_SHULKER_BOX, Items.PURPLE_DYE);
      lookup.put(Items.BLUE_SHULKER_BOX, Items.BLUE_DYE);
      lookup.put(Items.BROWN_SHULKER_BOX, Items.BROWN_DYE);
      lookup.put(Items.GREEN_SHULKER_BOX, Items.GREEN_DYE);
      lookup.put(Items.RED_SHULKER_BOX, Items.RED_DYE);
      lookup.put(Items.BLACK_SHULKER_BOX, Items.BLACK_DYE);
      itemByItem = Collections.unmodifiableMap(lookup);
   }
}
