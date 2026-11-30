package com.xiaohe66.mc.meteor.lotus;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;

public class VillagerSettingWarp {
   private final Setting<Boolean> a;
   private final SettingGroup b;
   private final Setting<VillagerType> c;
   private final Setting<List<Item>> d;
   private final Setting<Integer> e;
   private final Setting<Integer> f;
   private final Setting<Set<RegistryKey<Enchantment>>> g;

   public VillagerSettingWarp(Settings settings, SettingGroup settingGroup, String text, VillagerType villagerType, int number) {
      this.a = settingGroup.add(((Builder)((Builder)new Builder().name("交易_" + text)).defaultValue(false)).build());
      this.b = settings.createGroup("交易_" + text);
      this.c = this.b
         .add(
            ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name(text + "_村民类型"))
                     .defaultValue(villagerType))
                  .visible(() -> (Boolean)this.a.get() && villagerType == VillagerType.g))
               .build()
         );
      this.d = this.b
         .add(
            ((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
                     .name(text + "_交易"))
                  .filter(value -> ((VillagerType)this.c.get()).c().contains(value))
                  .defaultValue(villagerType.d().toArray(new Item[0]))
                  .visible(this.a::get))
               .build()
         );
      this.g = this.b
         .add(
            ((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)new meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder()
                     .name(text + "_附魔书"))
                  .visible(() -> (Boolean)this.a.get() && this.c.get() == VillagerType.f))
               .build()
         );
      this.e = this.b
         .add(
            ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                           .name(text + "_补给数量(组)"))
                        .description("每次补给的数量"))
                     .range(1, 27)
                     .sliderMax(27)
                     .defaultValue(number))
                  .visible(this.a::get))
               .build()
         );
      this.f = this.b
         .add(
            ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name(text + "_价格上限"))
                     .range(1, 64)
                     .sliderRange(1, 64)
                     .defaultValue(1))
                  .visible(this.a::get))
               .build()
         );
   }

   public VillagerSettingWarp(
      SettingGroup settingGroup,
      Setting<Boolean> setting,
      Setting<VillagerType> setting2,
      Setting<List<Item>> setting3,
      Setting<Integer> setting4,
      Setting<Integer> setting5,
      Setting<Set<RegistryKey<Enchantment>>> setting6
   ) {
      this.b = settingGroup;
      this.a = setting;
      this.c = setting2;
      this.d = setting3;
      this.e = setting4;
      this.f = setting5;
      this.g = setting6;
   }

   public boolean a() {
      return this.b() && !this.g().isEmpty();
   }

   public boolean b() {
      return (Boolean)this.a.get();
   }

   public VillagerType c() {
      return (VillagerType)this.c.get();
   }

   public List<Item> d() {
      return (List<Item>)this.d.get();
   }

   public int e() {
      return (Integer)this.e.get();
   }

   public int f() {
      return (Integer)this.f.get();
   }

   public Set<RegistryKey<Enchantment>> g() {
      return this.c() == VillagerType.f ? (Set)this.g.get() : Collections.emptySet();
   }
}
