package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.OminousBottleAmplifierComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;

public class RaidHelper extends BaseModule {
   private static final int b = 10;
   private static final int c = 32;
   private static final int d = 52;
   private static final int e = 8;
   private final Setting<RaidHelperMode> mode = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("模式")).description("周期模式: 按固定tick周期喝药; 检测Buff模式: 在<袭击之兆>消失前喝药; 一直喝: 背包里有药就连续喝"))
               .defaultValue(RaidHelperMode.a))
            .build()
      );
   private final Setting<Integer> cycleTicks = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("周期(tick)"))
                     .description("从开始喝药到下次开始喝药的tick数"))
                  .defaultValue(610))
               .range(100, 2400)
               .sliderRange(400, 1000)
               .visible(() -> this.mode.get() == RaidHelperMode.a))
            .build()
      );
   private final Setting<Integer> potionLeadTime = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("喝药提前量"))
                     .description("在<袭击之兆>消失的多少tick前喝药"))
                  .defaultValue(30))
               .range(0, 600)
               .sliderRange(0, 100)
               .visible(() -> this.mode.get() == RaidHelperMode.b))
            .build()
      );
   private final Setting<Boolean> keepOneBottle = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("保留一瓶"))
                     .description("当药快喝完时, 至少保留一瓶"))
                  .defaultValue(true))
               .visible(() -> this.mode.get() != RaidHelperMode.c))
            .build()
      );
   private final Setting<Integer> minPotionLevel = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("最低药等级"))
                  .description("只使用不低于该等级的不详之瓶(I~V)"))
               .defaultValue(2))
            .range(1, 5)
            .sliderRange(1, 5)
            .build()
      );
   private final Setting<Integer> maxPotionLevel = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("最高药等级"))
                  .description("只使用不高于该等级的不详之瓶(I~V)"))
               .defaultValue(4))
            .range(1, 5)
            .sliderRange(1, 5)
            .build()
      );
   private final Setting<Boolean> potionTimer = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("喝药计时"))
                  .description("是否输出喝药计时"))
               .defaultValue(true))
            .build()
      );
   public boolean a;
   private int o;
   private int p = -1;
   private int q = -1;
   private int r = -1;
   private int s = 2;
   private boolean t;
   private int u = -1;
   private boolean v;

   public RaidHelper() {
      super("A袭击助手", "挂机袭击塔使用。定时从背包里拿药、自动喝药后开启杀戮光环", -1);
   }

   public void onActivate() {
      this.a = false;
      this.t = false;
      this.o = 0;
      this.p = -1;
      this.r = -1;
      this.u = -1;
      this.v = false;
      this.a(false);
      if (this.mode.get() == RaidHelperMode.a) {
         this.q = 0;
      } else if (this.mode.get() == RaidHelperMode.b) {
         this.q = -1;
         if (!this.I()) {
            LotusUtils.d();
         }
      } else {
         this.q = -1;
      }
   }

   @EventHandler(priority = -100)
   private void onTick(Pre event) {
      if (this.h()) {
         this.o++;
         if (this.a) {
            this.w();
         } else {
            if (this.mode.get() == RaidHelperMode.a) {
               this.a();
            } else if (this.mode.get() == RaidHelperMode.b) {
               this.b();
            } else {
               this.c();
            }
         }
      }
   }

   private void a() {
      if (this.q < 0) {
         this.q = this.o;
      }

      int number = this.q - this.o;
      if (number > this.B()) {
         this.e(number);
      } else {
         LotusUtils.e();
         if (this.A()) {
            if (number <= 0) {
               this.x();
            }
         }
      }
   }

   private void b() {
      if (!this.K()) {
         int number = this.J();
         int number2 = (Integer)this.potionLeadTime.get();
         if (number >= number2 + this.B()) {
            this.f(number);
         } else {
            LotusUtils.e();
            if (this.A()) {
               if (number < number2) {
                  this.x();
               }
            }
         }
      }
   }

   private void c() {
      LotusUtils.e();
      if (!this.E()) {
         if (!this.v) {
            this.v = true;
            this.info("没有不详之瓶, 等待捡取", new Object[0]);
         }
      } else {
         this.v = false;
         if (this.A()) {
            this.x();
         }
      }
   }

   private void w() {
      if (this.z()) {
         this.y();
      } else {
         int number = this.o - this.p;
         if (this.mc.player.isUsingItem()) {
            this.t = true;
            if (number > 52) {
               this.warning("喝药超时(" + number + "tick), 放弃本次喝药", new Object[0]);
               this.y();
            }
         } else if (!this.t) {
            if (number <= 8) {
               if (!this.D()) {
                  this.A();
               } else {
                  this.a(true);
                  Utils.rightClick();
               }
            } else {
               this.warning("喝药未能开始, 放弃本次喝药", new Object[0]);
               this.y();
            }
         } else {
            this.y();
         }
      }
   }

   private void x() {
      LotusUtils.e();
      ItemStack stack = this.mc.player.getMainHandStack();
      if (!this.b(stack)) {
         this.warning("状态异常, 药不在主手上", new Object[0]);
      } else {
         this.p = this.o;
         this.u = stack.getCount();
         this.t = false;
         this.a = true;
         this.a(true);
         if (!this.mc.player.isUsingItem()) {
            Utils.rightClick();
         }

         this.info("开始喝药", new Object[0]);
      }
   }

   private void y() {
      int number = this.p;
      this.H();
      this.info("喝药结束", new Object[0]);
      if (this.mode.get() == RaidHelperMode.a) {
         this.q = number + (Integer)this.cycleTicks.get();
         if (this.q <= this.o) {
            this.q = this.o + 1;
         }
      }

      if (this.mode.get() != RaidHelperMode.c) {
         LotusUtils.d();
      }
   }

   private boolean z() {
      if (this.u < 0) {
         return false;
      } else {
         ItemStack stack = this.mc.player.getMainHandStack();
         if (stack.isEmpty()) {
            return true;
         } else {
            return stack.getItem() != Items.OMINOUS_BOTTLE ? true : stack.getCount() < this.u;
         }
      }
   }

   private boolean A() {
      if (this.D()) {
         this.r = -1;
         return true;
      } else {
         if (this.r < 0) {
            this.r = this.o;
         }

         if (!this.C()) {
            return false;
         } else {
            int number = this.o - this.r;
            if (number >= 0 && number <= 10) {
               this.s = number;
            }

            this.r = -1;
            return true;
         }
      }
   }

   private int B() {
      return Math.min(this.s + 1, 10);
   }

   private void e(int number) {
      if ((Boolean)this.potionTimer.get()) {
         if (number % 100 == 0) {
            this.info("距离下次喝药 : " + number + " tick", new Object[0]);
         }
      }
   }

   private void f(int number) {
      if ((Boolean)this.potionTimer.get() && number >= 0) {
         if (number % 100 == 0) {
            this.info("袭击之兆剩余 : " + number + " tick", new Object[0]);
         }
      }
   }

   private boolean C() {
      int number = this.G();
      if (number < 0) {
         this.error("缺少<不详之瓶>", new Object[0]);
         this.toggle();
         return false;
      } else {
         return this.a(value -> this.b(value) && a(value) == number, "缺少<不详之瓶>");
      }
   }

   private boolean D() {
      return this.b(this.mc.player.getMainHandStack());
   }

   private boolean E() {
      return this.G() >= 0;
   }

   private boolean F() {
      return (Boolean)this.keepOneBottle.get() && this.mode.get() != RaidHelperMode.c;
   }

   private int G() {
      int[] numbers = new int[6];
      PlayerInventory inventory = this.e();
      int number = this.n();

      for (int slotIndex = 0; slotIndex < number; slotIndex++) {
         ItemStack stack = inventory.getStack(slotIndex);
         if (this.b(stack)) {
            numbers[a(stack)] += stack.getCount();
         }
      }

      int number2 = -1;
      int number3 = 0;

      for (int index = (Integer)this.minPotionLevel.get(); index <= this.maxPotionLevel.get(); index++) {
         if (numbers[index] > number3) {
            number3 = numbers[index];
            number2 = index;
         }
      }

      return number2;
   }

   private static int a(ItemStack stack) {
      OminousBottleAmplifierComponent ominousBottleAmplifierComponent = (OminousBottleAmplifierComponent)stack.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
      return ominousBottleAmplifierComponent == null ? -1 : ominousBottleAmplifierComponent.value() + 1;
   }

   private boolean b(ItemStack stack) {
      if (stack.getItem() != Items.OMINOUS_BOTTLE) {
         return false;
      } else {
         int number = a(stack);
         return number >= this.minPotionLevel.get() && number <= this.maxPotionLevel.get() ? !this.F() || stack.getCount() > 1 : false;
      }
   }

   private void H() {
      this.a(false);
      this.a = false;
      this.t = false;
      this.u = -1;
   }

   private void a(boolean condition) {
      this.mc.options.useKey.setPressed(condition);
   }

   private boolean I() {
      return this.K() ? false : this.J() < (Integer)this.potionLeadTime.get();
   }

   private int J() {
      for (StatusEffectInstance statusEffectInstance : this.mc.player.getStatusEffects()) {
         RegistryEntry registryEntry = statusEffectInstance.getEffectType();
         if (registryEntry == StatusEffects.RAID_OMEN) {
            int number = statusEffectInstance.getDuration();
            return number < 0 ? Integer.MAX_VALUE : number;
         }
      }

      return -1;
   }

   private boolean K() {
      for (StatusEffectInstance statusEffectInstance : this.mc.player.getStatusEffects()) {
         RegistryEntry registryEntry = statusEffectInstance.getEffectType();
         if (registryEntry == StatusEffects.BAD_OMEN) {
            return true;
         }
      }

      return false;
   }

   public void onDeactivate() {
      this.H();
      if (this.mode.get() != RaidHelperMode.c) {
         LotusUtils.e();
      }
   }
}
