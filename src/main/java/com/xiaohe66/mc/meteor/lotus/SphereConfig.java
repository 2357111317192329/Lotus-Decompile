package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.StringSetting.Builder;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.util.math.BlockPos;

public class SphereConfig {
   public final Settings settings = new Settings();
   public final Setting<String> b;
   public final Setting<Boolean> c;
   public final Setting<BlockPos> d;
   public final Setting<Integer> e;
   public final Setting<Integer> f;
   public final Setting<SettingColor> g;
   public final Setting<Boolean> h;
   public final Setting<Integer> i;
   public final Setting<SettingColor> j;
   public final Setting<Integer> k;
   public final Setting<Boolean> l;
   public final Setting<Boolean> m;

   public SphereConfig(String text, BlockPos blockPos) {
      SettingGroup settingGroup = this.settings.getDefaultGroup();
      this.b = settingGroup.add(((Builder)((Builder)((Builder)new Builder().name("名称")).description("球体名称")).defaultValue(text)).build());
      this.c = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("启用"))
                  .description("是否渲染此球体"))
               .defaultValue(true))
            .build()
      );
      this.d = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.BlockPosSetting.Builder)((meteordevelopment.meteorclient.settings.BlockPosSetting.Builder)((meteordevelopment.meteorclient.settings.BlockPosSetting.Builder)new meteordevelopment.meteorclient.settings.BlockPosSetting.Builder()
                     .name("球心坐标"))
                  .description("球体中心位置"))
               .defaultValue(blockPos))
            .build()
      );
      this.e = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("半径"))
                  .description("球体半径(格)"))
               .defaultValue(128))
            .min(1)
            .sliderMax(128)
            .build()
      );
      this.f = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("分段数"))
                  .description("球体经纬线的分段数量，数值越大线框越平滑"))
               .defaultValue(128))
            .min(4)
            .sliderMax(256)
            .build()
      );
      this.g = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("线框颜色"))
               .description("球体线框的颜色"))
            .defaultValue(new SettingColor(51, 153, 255))
            .build()
      );
      this.h = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("显示可刷怪方块"))
                  .description("在球体内显示可刷怪方块的高亮"))
               .defaultValue(false))
            .build()
      );
      this.i = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("扫描间隔"))
                  .description("扫描可刷怪方块的间隔（tick），20 tick = 1秒"))
               .defaultValue(40))
            .min(1)
            .sliderMax(100)
            .build()
      );
      this.j = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("可刷怪方块颜色"))
               .description("可刷怪方块高亮的渲染颜色"))
            .defaultValue(new SettingColor(255, 0, 255, 100))
            .build()
      );
      this.k = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("渲染上限"))
                  .description("最多渲染的可刷怪方块数量，优先渲染离玩家近的"))
               .defaultValue(6666))
            .min(1)
            .sliderMax(66666)
            .build()
      );
      this.l = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("透视渲染"))
                  .description("可刷怪方块高亮是否透视显示"))
               .defaultValue(true))
            .build()
      );
      this.m = settingGroup.add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("含矮小生物"))
                  .description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也显示为可刷怪方块"))
               .defaultValue(false))
            .build()
      );
   }
}
