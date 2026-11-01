package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.orbit.EventHandler;

public class RaidHelper extends BaseModule {
   private final Setting<Integer> before = this.sgGeneral
      .add(new Builder().name("喝药提前量").description("在<袭击之兆>结束的多少tick前喝药").defaultValue(30).sliderRange(0, 32).build());
   private final Setting<Integer> drinkFailureTimeout = this.sgGeneral
      .add(new Builder().name("失败检测时间(秒)").description("当喝药时间超过该时间未完成时, 停止喝药并开启杀戮").defaultValue(5).sliderRange(0, 10).build());
   private final Setting<Boolean> one = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("保留一瓶").description("当药快喝完时, 至少保留一瓶").defaultValue(true).build());
   private final Setting<Boolean> showDrinkTimer = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("喝药计时").description("是否输出喝药计时").defaultValue(true).build());
   public boolean drinking;
   private long drinkStartTime;

   public RaidHelper() {
      super("A袭击助手", "挂机袭击塔使用。定时从背包里拿药、自动喝药后开启杀戮光环", 560, 800);
   }

   @Override
   public void onActivate() {
      this.setDelay(0);
      if (!this.needDrink()) {
         this.stopDrinking();
         LotusUtils.enableKillAura();
         this.setDelay();
      } else {
         this.drinking = false;
      }
   }

   @EventHandler(priority = -100)
   private void onTick(Pre var1) {
      if (!this.checkAndDecrement()) {
         if (this.showDrinkTimer.get()) {
            int var5 = this.getDelayTimer();
            if (var5 % 20 == 0) {
               int var3 = var5 / 20;
               if (var3 % 5 == 0) {
                  this.info("喝药计时 : " + var3);
               }
            }
         }
      } else {
         if (this.drinking) {
            long var2 = System.currentTimeMillis();
            if (this.needDrink() && var2 - this.drinkStartTime < this.drinkFailureTimeout.get() * 1000) {
               this.drink();
            } else {
               this.info("喝药结束");
               this.stopDrinking();
               LotusUtils.enableKillAura();
               this.setDelay();
            }
         } else {
            if (!this.needDrink()) {
               return;
            }

            LotusUtils.disableKillAura();
            boolean var4 = this.ensureBottleInMainHand();
            if (!var4) {
               return;
            }

            this.info("开始喝药");
            this.drinkStartTime = System.currentTimeMillis();
            this.drink();
         }
      }
   }

   private void drink() {
      int var1 = this.getMainSlot();
      ItemStack var2 = this.getItemStack(var1);
      if (!this.isOminousBottle(var2)) {
         this.warning("状态异常, 药不在主手上");
         this.ensureBottleInMainHand();
      } else {
         this.setPressed(true);
         if (!this.mc.player.isUsingItem()) {
            Utils.rightClick();
         }

         this.drinking = true;
      }
   }

   private boolean ensureBottleInMainHand() {
      return this.ensureItemInMainHand(this::isOminousBottle, "缺少<不详之瓶>");
   }

   private boolean isOminousBottle(ItemStack stack) {
      return stack.getItem() == Items.OMINOUS_BOTTLE && (!this.one.get() || stack.getCount() > 1);
   }

   private void stopDrinking() {
      this.setPressed(false);
      this.drinking = false;
   }

   private void setPressed(boolean pressed) {
      this.mc.options.useKey.setPressed(pressed);
   }

   private boolean needDrink() {
      return !this.hasBadOmen() && !this.hasRaidOmen();
   }

   private boolean hasBadOmen() {
      for (StatusEffectInstance var3 : this.mc.player.getStatusEffects()) {
         RegistryEntry var4 = var3.getEffectType();
         if (var4 == StatusEffects.BAD_OMEN) {
            return true;
         }
      }

      return false;
   }

   private boolean hasRaidOmen() {
      for (StatusEffectInstance var3 : this.mc.player.getStatusEffects()) {
         RegistryEntry var4 = var3.getEffectType();
         if (var4 == StatusEffects.RAID_OMEN) {
            return var3.getDuration() >= this.before.get();
         }
      }

      return false;
   }

   @Override
   public void onDeactivate() {
      this.stopDrinking();
      LotusUtils.disableKillAura();
   }
}
