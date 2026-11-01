package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.client.gui.screen.recipebook.RecipeResultCollection;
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
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class AutoCrafting extends BaseModule {
   private static final Logger log = LoggerFactory.getLogger(AutoCrafting.class);
   private static final Map<Item, Item> kitColorMap;
   private final Setting<List<Item>> craftingItems = this.sgGeneral
      .add(new Builder().name("合成物品").description("需要合成的物品").defaultValue(List.of()).build());
   private final Setting<Keybind> keybind1 = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
            .name("合成键")
            .description("合成键")
            .defaultValue(Keybind.fromKey(67))
            .action(() -> this.keydown(false))
            .build()
      );
   private final Setting<Keybind> keybind2 = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
            .name("丢出合成键")
            .description("丢出合成键")
            .defaultValue(Keybind.fromKey(86))
            .action(() -> this.keydown(true))
            .build()
      );
   private final Setting<AutoCrafting.FireworkSpeed> fireworkSpeed = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("烟花速度"))
                  .description("合成烟花时使用的火药数量（决定飞行速度）"))
               .defaultValue(AutoCrafting.FireworkSpeed.三速))
            .build()
      );
   private final Setting<Boolean> closeScreen = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("关闭界面").description("在合成完毕后关闭界面").defaultValue(true).build());
   private static final long KIT_PLACE_TIMEOUT_MS = 1000L;
   private Item needItem;
   private boolean doing;
   private boolean isDrop;
   private boolean kitPlacedPending;
   private long kitPlacedTime;
   private int needGunpowderCount;
   private Item smithingItem1;
   private Item smithingItem2;
   private Item smithingItem3;
   private ArmorTrim smithingTrim;

   public AutoCrafting() {
      super("S自动合成", "必须在工作台或锻造台使用。工作台可自动识别配方或手动选择合成物品；锻造台可识别已放置的配方并循环合成。", 3);
   }

   @EventHandler
   private void onTick(Pre var1) {
      if (this.checkAndDecrement()) {
         if (this.doing) {
            if (this.mc.player.currentScreenHandler instanceof CraftingScreenHandler var2) {
               if (this.craftingItems.get().isEmpty()) {
                  return;
               }

               this.doCrafting(var2);
            } else if (this.mc.player.currentScreenHandler instanceof SmithingScreenHandler var3) {
               if (this.smithingItem1 == null && this.smithingItem2 == null && this.smithingItem3 == null) {
                  this.finish();
                  return;
               }

               this.doSmithing(var3);
            } else {
               this.finish();
            }
         }
      }
   }

   private void doCrafting(CraftingScreenHandler craftingScreenHandler) {
      if (this.needItem == Items.FIREWORK_ROCKET) {
         this.doFireworkCrafting(craftingScreenHandler);
      } else if (HeItemUtils.isShulkerBox(this.needItem)) {
         this.margeKit(craftingScreenHandler);
      } else {
         Map var2 = this.getRecipeIdMap();
         if (var2.containsKey(this.needItem)) {
            NetworkRecipeId var3 = (NetworkRecipeId)var2.get(this.needItem);
            this.mc.interactionManager.clickRecipe(craftingScreenHandler.syncId, var3, true);
            SlotActionType var4 = this.isDrop ? SlotActionType.THROW : SlotActionType.QUICK_MOVE;
            this.mc.interactionManager.clickSlot(craftingScreenHandler.syncId, 0, 1, var4, this.mc.player);
            this.setDelay();
         } else {
            this.finish();
         }
      }
   }

   private void doSmithing(SmithingScreenHandler smithingScreenHandler) {
      ItemStack var2 = smithingScreenHandler.getSlot(3).getStack();
      if (!var2.isEmpty()) {
         ArmorTrim var3 = (ArmorTrim)var2.get(DataComponentTypes.TRIM);
         if (var3 != null) {
            this.smithingTrim = var3;
         }

         if (this.isDrop) {
            InvUtils.drop().slotId(3);
         } else {
            InvUtils.shiftClick().slotId(3);
         }
      } else if (smithingScreenHandler.getSlot(0).getStack().isEmpty() && this.smithingItem1 != null && this.smithingItem1 != Items.AIR) {
         ItemStack var6 = this.findPlayerStack(var1 -> var1.getItem() == this.smithingItem1);
         if (var6.isEmpty()) {
            this.finish();
            return;
         }

         InvUtils.shiftClick().slot(this.getCurPlayerSlot());
      } else if (smithingScreenHandler.getSlot(1).getStack().isEmpty() && this.smithingItem2 != null && this.smithingItem2 != Items.AIR) {
         ItemStack var5 = this.findPlayerStack(var1 -> {
            if (var1.getItem() != this.smithingItem2) {
               return false;
            } else if (this.smithingTrim != null) {
               ArmorTrim var2x = (ArmorTrim)var1.get(DataComponentTypes.TRIM);
               return !this.smithingTrim.equals(var2x);
            } else {
               return true;
            }
         });
         if (var5.isEmpty()) {
            this.finish();
            return;
         }

         InvUtils.shiftClick().slot(this.getCurPlayerSlot());
      } else if (smithingScreenHandler.getSlot(2).getStack().isEmpty() && this.smithingItem3 != null && this.smithingItem3 != Items.AIR) {
         ItemStack var4 = this.findPlayerStack(var1 -> var1.getItem() == this.smithingItem3);
         if (var4.isEmpty()) {
            this.finish();
            return;
         }

         InvUtils.shiftClick().slot(this.getCurPlayerSlot());
      }

      this.setDelay();
   }

   private void margeKit(CraftingScreenHandler craftingScreenHandler) {
      ItemStack var2 = craftingScreenHandler.getOutputSlot().getStack();
      if (var2.getItem() == this.needItem) {
         this.kitPlacedPending = false;
         if (this.isDrop) {
            InvUtils.drop().slotId(0);
         } else {
            InvUtils.shiftClick().slotId(0);
         }

         this.setDelay();
      } else {
         Item var3 = kitColorMap.get(this.needItem);
         boolean var4 = true;
         boolean var5 = true;

         for (int var6 = 1; var6 <= 9; var6++) {
            Item var7 = craftingScreenHandler.getSlot(var6).getStack().getItem();
            if (HeItemUtils.isShulkerBox(var7)) {
               var4 = false;
            }

            if (var7 == var3) {
               var5 = false;
            }
         }

         if (var4) {
            if (this.kitPlacedPending) {
               if (System.currentTimeMillis() - this.kitPlacedTime < 1000L) {
                  this.setDelay();
                  return;
               }

               this.kitPlacedPending = false;
            }

            ItemStack var8 = this.findPlayerStack(var1 -> HeItemUtils.isShulkerBox(var1.getItem()) && var1.getItem() != this.needItem);
            if (var8.isEmpty()) {
               this.finish();
            } else {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               this.kitPlacedPending = true;
               this.kitPlacedTime = System.currentTimeMillis();
               this.setDelay();
            }
         } else if (var5) {
            this.kitPlacedPending = false;
            ItemStack var9 = this.findPlayerStack(var1 -> var1.getItem() == var3);
            if (var9.isEmpty()) {
               this.finish();
            } else {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               this.setDelay();
            }
         } else {
            this.setDelay();
         }
      }
   }

   private int getFireworkFlightDuration(ItemStack stack) {
      if (stack.getItem() != Items.FIREWORK_ROCKET) {
         return -1;
      }

      FireworksComponent var2 = (FireworksComponent)stack.get(DataComponentTypes.FIREWORKS);
      return var2 == null ? -1 : var2.flightDuration();
   }

   private void doFireworkCrafting(CraftingScreenHandler craftingScreenHandler) {
      ItemStack var2 = craftingScreenHandler.getOutputSlot().getStack();
      if (var2.getItem() == Items.FIREWORK_ROCKET) {
         int var3 = this.getFireworkFlightDuration(var2);
         if (var3 == this.needGunpowderCount) {
            if (this.isDrop) {
               InvUtils.drop().slotId(0);
            } else {
               InvUtils.shiftClick().slotId(0);
            }

            this.setDelay();
            return;
         }
      }

      int var7 = 0;
      int var4 = 0;

      for (int var5 = 1; var5 <= 9; var5++) {
         ItemStack var6 = craftingScreenHandler.getSlot(var5).getStack();
         if (var6.getItem() == Items.PAPER) {
            var7++;
         } else if (var6.getItem() == Items.GUNPOWDER) {
            var4++;
         } else if (!var6.isEmpty()) {
            this.warning("工作台上存在错误的材料");
            this.finish();
            return;
         }
      }

      if (var7 <= 0) {
         ItemStack var8 = this.findPlayerStack(var0 -> var0.getItem() == Items.PAPER);
         if (var8.isEmpty()) {
            this.finish();
         } else {
            InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            this.setDelay();
         }
      } else if (var4 > this.needGunpowderCount) {
         for (int var9 = 1; var9 <= 9; var9++) {
            if (craftingScreenHandler.getSlot(var9).getStack().getItem() == Items.GUNPOWDER) {
               InvUtils.shiftClick().slotId(var9);
               this.setDelay();
               return;
            }
         }
      } else if (var4 < this.needGunpowderCount) {
         ItemStack var10 = this.findPlayerStack(var0 -> var0.getItem() == Items.GUNPOWDER);
         if (var10.isEmpty()) {
            this.finish();
         } else {
            InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            this.setDelay();
         }
      } else {
         this.setDelay();
      }
   }

   private void keydown(boolean isDrop) {
      if (this.isReady()) {
         if (this.mc.player.currentScreenHandler instanceof CraftingScreenHandler var2) {
            if (!isDrop) {
               FindItemResult var11 = InvUtils.find(ItemStack::isEmpty, 0, 35);
               if (!var11.found()) {
                  this.info("需要至少留一个空位");
                  return;
               }
            }

            Item var12 = Items.AIR;
            Slot var5 = var2.getOutputSlot();
            ItemStack var6 = var5.getStack();
            if (!var6.isEmpty()) {
               if (!this.craftingItems.get().contains(var6.getItem())) {
                  this.craftingItems.get().add(var6.getItem());
               }

               var12 = var6.getItem();
            }

            if (var12 == Items.AIR) {
               Map<Item, NetworkRecipeId> var7 = this.getRecipeIdMap();

               for (Entry var9 : var7.entrySet()) {
                  Item var10 = (Item)var9.getKey();
                  if (this.craftingItems.get().contains(var10)) {
                     var12 = var10;
                     if (kitColorMap.containsKey(var10)) {
                        break;
                     }
                  }
               }
            }

            if (var12 == Items.AIR) {
               return;
            }

            if (var12 == Items.FIREWORK_ROCKET) {
               this.needGunpowderCount = this.fireworkSpeed.get().getGunpowderCount();
            }

            this.needItem = var12;
            this.doing = true;
            this.isDrop = isDrop;
            this.kitPlacedPending = false;
            this.info("合成物品: " + Names.get(var12));
         } else if (this.mc.player.currentScreenHandler instanceof SmithingScreenHandler var3) {
            if (!isDrop) {
               FindItemResult var14 = InvUtils.find(ItemStack::isEmpty, 0, 35);
               if (!var14.found()) {
                  this.info("需要至少留一个空位");
                  return;
               }
            }

            ItemStack var15 = var3.getSlot(0).getStack();
            ItemStack var16 = var3.getSlot(1).getStack();
            ItemStack var17 = var3.getSlot(2).getStack();
            ItemStack var18 = var3.getSlot(3).getStack();
            if (var18.isEmpty() && (var15.isEmpty() || var16.isEmpty() || var17.isEmpty())) {
               return;
            }

            if (!var18.isEmpty()) {
               this.smithingTrim = (ArmorTrim)var18.get(DataComponentTypes.TRIM);
            }

            this.smithingItem1 = var15.isEmpty() ? null : var15.getItem();
            this.smithingItem2 = var16.isEmpty() ? null : var16.getItem();
            this.smithingItem3 = var17.isEmpty() ? null : var17.getItem();
            this.needItem = var18.isEmpty() ? Items.AIR : var18.getItem();
            this.doing = true;
            this.isDrop = isDrop;
            this.kitPlacedPending = false;
            this.info("锻造台合成: " + (this.needItem == Items.AIR ? "已识别配方" : Names.get(this.needItem)));
         } else {
            this.doing = false;
         }
      }
   }

   private void closeCurScreenIfNeed() {
      if (this.closeScreen.get()) {
         HeInvUtils.closeCurScreen();
      }
   }

   private void finish() {
      this.info("合成结束");
      this.doing = false;
      this.smithingItem1 = null;
      this.smithingItem2 = null;
      this.smithingItem3 = null;
      this.smithingTrim = null;
      this.closeCurScreenIfNeed();
   }

   private Map<Item, NetworkRecipeId> getRecipeIdMap() {
      Map var1 = new HashMap();
      ClientRecipeBook var2 = this.mc.player.getRecipeBook();

      for (RecipeResultCollection var4 : var2.getOrderedResults()) {
         for (RecipeDisplayEntry var7 : var4.filter(RecipeResultCollection.RecipeFilterMode.CRAFTABLE)) {
            RecipeDisplay var8 = var7.display();

            for (ItemStack var11 : var8.result().getStacks(SlotDisplayContexts.createParameters(this.mc.world))) {
               Item var12 = var11.getItem();
               if (this.craftingItems.get().contains(var12)) {
                  var1.put(var12, var7.id());
               }
            }
         }
      }

      return var1;
   }

   static {
      Map var0 = new HashMap();
      var0.put(Items.WHITE_SHULKER_BOX, Items.WHITE_DYE);
      var0.put(Items.ORANGE_SHULKER_BOX, Items.ORANGE_DYE);
      var0.put(Items.MAGENTA_SHULKER_BOX, Items.MAGENTA_DYE);
      var0.put(Items.LIGHT_BLUE_SHULKER_BOX, Items.LIGHT_BLUE_DYE);
      var0.put(Items.YELLOW_SHULKER_BOX, Items.YELLOW_DYE);
      var0.put(Items.LIME_SHULKER_BOX, Items.LIME_DYE);
      var0.put(Items.PINK_SHULKER_BOX, Items.PINK_DYE);
      var0.put(Items.GRAY_SHULKER_BOX, Items.GRAY_DYE);
      var0.put(Items.LIGHT_GRAY_SHULKER_BOX, Items.LIGHT_GRAY_DYE);
      var0.put(Items.CYAN_SHULKER_BOX, Items.CYAN_DYE);
      var0.put(Items.PURPLE_SHULKER_BOX, Items.PURPLE_DYE);
      var0.put(Items.BLUE_SHULKER_BOX, Items.BLUE_DYE);
      var0.put(Items.BROWN_SHULKER_BOX, Items.BROWN_DYE);
      var0.put(Items.GREEN_SHULKER_BOX, Items.GREEN_DYE);
      var0.put(Items.RED_SHULKER_BOX, Items.RED_DYE);
      var0.put(Items.BLACK_SHULKER_BOX, Items.BLACK_DYE);
      kitColorMap = Collections.unmodifiableMap(var0);
   }

   public enum FireworkSpeed {
      一速,
      二速,
      三速;

      FireworkSpeed() {
      }

      public int getGunpowderCount() {
         return this.ordinal() + 1;
      }
   }
}
