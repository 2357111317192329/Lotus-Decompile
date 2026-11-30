package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;

public class PreviewTool extends BaseModule {
   private final SettingGroup boxIconSettings = this.settings.createGroup("盒子图标");
   public final Setting<Boolean> showBoxIcon = this.boxIconSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("盒子图标")).description("显示盒子数量最多的物品(以组为单位)")).defaultValue(true)).build());
   private final Setting<Double> iconScale = this.boxIconSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("图标比例"))
               .description("盒子图标比例"))
            .defaultValue(0.4)
            .sliderRange(0.1, 1.0)
            .build()
      );
   private final Setting<Integer> iconOffsetX = this.boxIconSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("图标偏移量X"))
                  .description("偏移量"))
               .defaultValue(7))
            .sliderRange(-20, 20)
            .build()
      );
   private final Setting<Integer> iconOffsetY = this.boxIconSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("图标偏移量Y"))
                  .description("偏移量"))
               .defaultValue(7))
            .sliderRange(-20, 20)
            .build()
      );
   private final SettingGroup boxPreviewSettings = this.settings.createGroup("盒子预览");
   public final Setting<Boolean> showBoxPreview = this.boxPreviewSettings
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("盒子预览")).description("鼠标悬停在盒子/收纳袋上时显示内容预览，按一下固定键可固定预览；固定后鼠标放在预览中的盒子/收纳袋上再按固定键，可再固定一层预览"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Keybind> pinKey = this.boxPreviewSettings
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                     .name("固定按键"))
                  .description("固定盒子预览的按键"))
               .defaultValue(Keybind.fromKey(341)))
            .build()
      );
   private final SettingGroup containerMarkerSettings = this.settings.createGroup("容器标识");
   public final Setting<Boolean> showContainerMarker = this.containerMarkerSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("容器标识")).description("展示打开过的容器中占比最高的物品，在容器朝向玩家的那一面显示图标")).defaultValue(true)).build());
   private final Setting<Double> markerScale = this.containerMarkerSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("标识大小"))
               .description("容器标识图标的显示大小"))
            .defaultValue(1.0)
            .sliderRange(0.5, 2.0)
            .build()
      );
   private final Setting<Integer> markerDistance = this.containerMarkerSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("标识距离"))
                  .description("超过此距离不显示容器标识"))
               .defaultValue(32))
            .min(4)
            .sliderMax(64)
            .build()
      );
   private final Setting<Boolean> highlightChests = this.containerMarkerSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("高亮箱子")).description("高亮显示包含快捷栏选中物品的箱子")).defaultValue(true)).build());
   private final Setting<Boolean> highlightItemFrames = this.containerMarkerSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("高亮展示框")).description("高亮显示包含快捷栏选中物品的展示框")).defaultValue(true)).build());
   private final Setting<Integer> highlightDistance = this.containerMarkerSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("高亮距离"))
                  .description("超过此距离不显示高亮效果"))
               .defaultValue(64))
            .min(4)
            .sliderMax(128)
            .build()
      );
   public final Setting<SettingColor> highlightColor = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("高亮颜色"))
            .defaultValue(new Color(255, 215, 0, 64))
            .build()
      );
   private final Setting<Boolean> persistCache = this.containerMarkerSettings
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("持久化缓存")).description("将容器标识缓存保存到硬盘（Lotus/container-mark 目录下），重启游戏后恢复"))
                  .defaultValue(false))
               .onChanged(this::a))
            .build()
      );
   private final SettingGroup boxSpreadSettings = this.settings.createGroup("盒子平铺");
   public final Setting<Boolean> spreadBoxes = this.boxSpreadSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("盒子平铺")).description("将kit在界面中平铺显示")).defaultValue(true)).build());
   private final Setting<Integer> topMargin = this.boxSpreadSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("上边距"))
                  .description("上边距"))
               .defaultValue(6))
            .min(0)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> leftMargin = this.boxSpreadSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("左边距"))
                  .description("左边距"))
               .defaultValue(6))
            .min(0)
            .sliderMax(500)
            .build()
      );
   private final Setting<Integer> spacing = this.boxSpreadSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("间距"))
                  .description("间距"))
               .defaultValue(4))
            .min(0)
            .sliderMax(10)
            .build()
      );
   private final Setting<Double> scale = this.boxSpreadSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("缩放"))
               .description("平铺区域的缩放比例"))
            .defaultValue(1.0)
            .sliderRange(0.5, 1.5)
            .build()
      );
   private final Setting<Boolean> compactMode = this.boxSpreadSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("紧凑模式")).description("将相同物品合并显示，节省空间")).defaultValue(true)).build());
   private final Setting<Integer> backgroundOpacity = this.boxSpreadSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("背景透明度"))
                  .description("盒子背景的不透明度"))
               .defaultValue(30))
            .min(0)
            .sliderMax(255)
            .build()
      );
   private final KitIconRenderer kitIconRenderer = new KitIconRenderer(this.iconScale, this.iconOffsetX, this.iconOffsetY);
   private final KitSpreadRenderer kitSpreadRenderer = new KitSpreadRenderer(this.topMargin, this.leftMargin, this.spacing, this.scale, this.compactMode, this.backgroundOpacity);
   private final BoxPreviewRenderer boxPreviewRenderer = new BoxPreviewRenderer(this.showBoxPreview, this.pinKey);
   private final ContainerMarkRenderer containerMarkRenderer = new ContainerMarkRenderer(this.markerScale, this.markerDistance, this.persistCache);
   private final ContainerHighlightRenderer containerHighlightRenderer = new ContainerHighlightRenderer(this.containerMarkRenderer, this.highlightChests, this.highlightItemFrames, this.highlightDistance, this.highlightColor, this.markerDistance);

   public PreviewTool() {
      super("V预览器", "盒子小图标预览、盒子内容平铺、容器标识");
   }

   public void a() {
      this.b();
      this.containerMarkRenderer.d();
   }

   @EventHandler
   private void onOpenScreen(ScreenRenderEvent event) {
      if ((Boolean)this.spreadBoxes.get() && this.mc.currentScreen instanceof HandledScreen) {
         this.kitSpreadRenderer.a(event);
      }
   }

   @EventHandler
   private void onMouseScroll(MouseScrollEvent event) {
      if ((Boolean)this.spreadBoxes.get() && this.mc.currentScreen instanceof HandledScreen) {
         this.kitSpreadRenderer.a(event);
      }
   }

   @EventHandler
   private void onHandledScreenRenderEvent(HandledScreenRenderEvent event) {
      if (this.mc.currentScreen instanceof HandledScreen handledScreen) {
         if ((Boolean)this.showBoxPreview.get()) {
            this.boxPreviewRenderer.a(event.c(), event.d(), event.k());
         }

         ScreenHandler screenHandler = handledScreen.getScreenHandler();
         this.containerMarkRenderer.a(screenHandler);
         if ((Boolean)this.showBoxIcon.get()) {
            this.kitIconRenderer.a(event.a(), screenHandler.slots);
         }
      }
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      this.containerMarkRenderer.f();
      if ((Boolean)this.showBoxIcon.get() && !(this.mc.currentScreen instanceof HandledScreen)) {
         this.kitIconRenderer.a(event.drawContext);
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      this.containerMarkRenderer.g();
      if ((Boolean)this.showContainerMarker.get() && this.h()) {
         this.containerHighlightRenderer.a(event);
      }
   }

   @EventHandler
   private void onContainerTooltipText(ContainerTooltipTextEvent event) {
      this.boxPreviewRenderer.a(event);
   }

   @EventHandler
   private void onTooltipData(TooltipDataEvent event) {
      this.boxPreviewRenderer.a(event);
   }

   @EventHandler
   private void onScreenClose(ScreenCloseEvent event) {
      this.boxPreviewRenderer.a();
   }

   @EventHandler
   private void onIsPointOverSlot(IsPointOverSlotEvent event) {
      this.boxPreviewRenderer.a(event);
   }

   @EventHandler
   private void onDrawMouseoverTooltip(DrawMouseoverTooltipEvent event) {
      this.boxPreviewRenderer.a(event);
   }

   @EventHandler
   private void onInteractBlock(InteractBlockEvent event) {
      this.containerMarkRenderer.a(event);
   }

   @EventHandler
   private void onOpenScreen(OpenScreenEvent event) {
      this.containerMarkRenderer.a(event);
   }

   @EventHandler
   private void onWorldEntityRender(WorldEntityRenderEvent event) {
      if ((Boolean)this.showContainerMarker.get() && this.h()) {
         this.containerMarkRenderer.a(event);
      }
   }

   private void a(Boolean condition) {
      if (Boolean.FALSE.equals(condition)) {
         this.containerMarkRenderer.e();
         this.b();
      }
   }

   private void b() {
      this.containerMarkRenderer.h();
      this.containerHighlightRenderer.a();
      this.boxPreviewRenderer.b();
   }

   public void onDeactivate() {
      this.containerMarkRenderer.c();
      this.b();
   }
}
