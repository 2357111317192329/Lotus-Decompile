package com.xiaohe66.mc.meteor.lotus;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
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

public class AutoHelmet extends BaseModule {
   private final SettingGroup defaultSettingGroup2 = this.settings.getDefaultGroup();
   private final Setting<Integer> detectionDistance = this.defaultSettingGroup2
      .add(((Builder)((Builder)((Builder)new Builder().name("检测距离")).description("检测猪灵的距离。")).defaultValue(10)).min(1).sliderMax(40).build());
   private final Setting<Integer> detectionTicks = this.defaultSettingGroup2
      .add(((Builder)((Builder)((Builder)new Builder().name("检测时间-tick")).description("检测持续多少时间后开始切换头盔")).defaultValue(5)).min(1).sliderMax(64).build());
   private final Setting<Boolean> ignoreEmpty = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("忽略空"))
                  .description("没有穿戴头盔时, 不做切换"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Set<RegistryKey<Enchantment>>> avoidedEnchantments = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)new meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder()
                  .name("避免的附魔"))
               .description("应该避免的附魔."))
            .defaultValue(new RegistryKey[]{Enchantments.BINDING_CURSE, Enchantments.FROST_WALKER})
            .build()
      );
   private final Object2IntMap<RegistryEntry<Enchantment>> object2IntMap = new Object2IntOpenHashMap();
   private long g;
   private boolean h;

   public AutoHelmet() {
      super("L自动头盔", "附近有猪灵时自动换上金头盔", 20);
   }

   public void onActivate() {
      this.h = false;
   }

   @EventHandler
   private void onPreTick(Pre event) {
      if (this.h()) {
         if (this.d()) {
            ItemStack stack = this.mc.player.getEquippedStack(EquipmentSlot.HEAD);
            Utils.getEnchantments(stack, this.object2IntMap);
            if (!this.object2IntMap.containsKey(Enchantments.BINDING_CURSE)) {
               boolean condition = this.a();
               Item item = stack.getItem();
               if (condition) {
                  if (item == Items.GOLDEN_HELMET) {
                     return;
                  }

                  if (!this.h) {
                     this.h = true;
                     this.g = this.i();
                     return;
                  }

                  ItemStack stack2 = this.a((java.util.function.Predicate<ItemStack>) value -> value.getItem() == Items.GOLDEN_HELMET && !this.b());
                  if (stack2.isEmpty()) {
                     stack2 = this.a((java.util.function.Predicate<ItemStack>) value2 -> (value2.getItem() == Items.DIAMOND_HELMET || value2.getItem() == Items.NETHERITE_HELMET) && !this.b());
                  }

                  if (!stack2.isEmpty() && item != stack2.getItem() && this.g + ((Integer)this.detectionTicks.get()).intValue() < this.i()) {
                     if ((Boolean)this.ignoreEmpty.get() && item == Items.AIR) {
                        return;
                     }

                     this.a(this.t(), 3);
                     this.l();
                  }
               } else {
                  this.h = false;
                  if (item == Items.DIAMOND_HELMET || item == Items.NETHERITE_HELMET) {
                     return;
                  }

                  ItemStack stack3 = this.a((java.util.function.Predicate<ItemStack>) value3 -> (value3.getItem() == Items.DIAMOND_HELMET || value3.getItem() == Items.NETHERITE_HELMET) && !this.b());
                  if (!stack3.isEmpty() && item != stack3.getItem()) {
                     if ((Boolean)this.ignoreEmpty.get() && item == Items.AIR) {
                        return;
                     }

                     this.a(this.t(), 3);
                     this.l();
                  }
               }
            }
         }
      }
   }

   private boolean a() {
      boolean condition = false;

      for (Entity entity : this.mc.world.getEntities()) {
         if (entity != this.mc.player) {
            if (entity instanceof PlayerEntity) {
               if (a(entity, this.mc.player, ((Integer)this.detectionDistance.get()).intValue())) {
                  return false;
               }
            } else if (entity instanceof PiglinEntity && a(entity, this.mc.player, ((Integer)this.detectionDistance.get()).intValue())) {
               condition = true;
            }
         }
      }

      return condition;
   }

   public static boolean a(Entity entity, Entity entity2, double decimalValue) {
      return entity.squaredDistanceTo(entity2) <= decimalValue * decimalValue;
   }

   private boolean b() {
      ObjectIterator objectIterator = this.object2IntMap.keySet().iterator();

      while (objectIterator.hasNext()) {
         RegistryEntry registryEntry = (RegistryEntry)objectIterator.next();
         if (registryEntry.matches(((Set)this.avoidedEnchantments.get())::contains)) {
            return true;
         }
      }

      return false;
   }

   private void a(int number, int number2) {
      InvUtils.move().from(number).toArmor(number2);
      this.info("切换盔甲", new Object[0]);
   }
}
