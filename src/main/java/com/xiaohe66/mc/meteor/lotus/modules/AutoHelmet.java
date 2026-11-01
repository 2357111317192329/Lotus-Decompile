package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;

public class AutoHelmet extends BaseModule {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> distance = this.sgGeneral
      .add(new Builder().name("检测距离").description("检测猪灵的距离。").defaultValue(10).min(1).sliderMax(40).build());
   private final Setting<Integer> minTime = this.sgGeneral
      .add(new Builder().name("检测时间-tick").description("检测持续多少时间后开始切换头盔").defaultValue(5).min(1).sliderMax(64).build());
   private final Setting<Boolean> ignoreEmpty = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("忽略空").description("没有穿戴头盔时, 不做切换").defaultValue(true).build());
   private final Setting<Set<RegistryKey<Enchantment>>> avoidedEnchantments = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder()
            .name("避免的附魔")
            .description("应该避免的附魔.")
            .defaultValue(Enchantments.BINDING_CURSE, Enchantments.FROST_WALKER)
            .build()
      );
   private final Object2IntMap<RegistryEntry<Enchantment>> enchantments = new Object2IntOpenHashMap<>();
   private long lastPiglinTime;
   private boolean timing;

   public AutoHelmet() {
      super("L自动头盔", "附近有猪灵时自动换上金头盔", 20);
   }

   @Override
   public void onActivate() {
      this.timing = false;
   }

   @EventHandler
   private void onPreTick(Pre var1) {
      if (this.isReady()) {
         if (this.checkAndDecrement()) {
            ItemStack var2 = this.mc.player.getEquippedStack(EquipmentSlot.HEAD);
            Utils.getEnchantments(var2, this.enchantments);
            if (!this.enchantments.containsKey(Enchantments.BINDING_CURSE)) {
               boolean var3 = this.needGold();
               Item var4 = var2.getItem();
               if (var3) {
                  if (var4 == Items.GOLDEN_HELMET) {
                     return;
                  }

                  if (!this.timing) {
                     this.timing = true;
                     this.lastPiglinTime = this.mcTime();
                     return;
                  }

                  ItemStack var5 = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.GOLDEN_HELMET && !this.hasAvoidedEnchantment());
                  if (var5.isEmpty()) {
                     var5 = this.findPlayerStack(
                        itemStack -> (itemStack.getItem() == Items.DIAMOND_HELMET || itemStack.getItem() == Items.NETHERITE_HELMET)
                           && !this.hasAvoidedEnchantment()
                     );
                  }

                  if (!var5.isEmpty() && var4 != var5.getItem() && this.lastPiglinTime + this.minTime.get().intValue() < this.mcTime()) {
                     if (this.ignoreEmpty.get() && var4 == Items.AIR) {
                        return;
                     }

                     this.swap(this.getCurPlayerSlot(), 3);
                     this.setDelay();
                  }
               } else {
                  this.timing = false;
                  if (var4 == Items.DIAMOND_HELMET || var4 == Items.NETHERITE_HELMET) {
                     return;
                  }

                  ItemStack var6 = this.findPlayerStack(
                     itemStack -> (itemStack.getItem() == Items.DIAMOND_HELMET || itemStack.getItem() == Items.NETHERITE_HELMET) && !this.hasAvoidedEnchantment()
                  );
                  if (!var6.isEmpty() && var4 != var6.getItem()) {
                     if (this.ignoreEmpty.get() && var4 == Items.AIR) {
                        return;
                     }

                     this.swap(this.getCurPlayerSlot(), 3);
                     this.setDelay();
                  }
               }
            }
         }
      }
   }

   private boolean needGold() {
      boolean var1 = false;

      for (Entity var3 : this.mc.world.getEntities()) {
         if (var3 != this.mc.player) {
            if (var3 instanceof PlayerEntity) {
               if (isWithinDistance(var3, this.mc.player, this.distance.get().intValue())) {
                  return false;
               }
            } else if (var3 instanceof PiglinEntity && isWithinDistance(var3, this.mc.player, this.distance.get().intValue())) {
               var1 = true;
            }
         }
      }

      return var1;
   }

   public static boolean isWithinDistance(Entity var0, Entity var1, double var2) {
      return var0.squaredDistanceTo(var1) <= var2 * var2;
   }

   private boolean hasAvoidedEnchantment() {
      for (RegistryEntry var2 : this.enchantments.keySet()) {
         if (var2.matches(this.avoidedEnchantments.get()::contains)) {
            return true;
         }
      }

      return false;
   }

   private void swap(int from, int armorSlotId) {
      InvUtils.move().from(from).toArmor(armorSlotId);
      this.info("切换盔甲");
   }
}
