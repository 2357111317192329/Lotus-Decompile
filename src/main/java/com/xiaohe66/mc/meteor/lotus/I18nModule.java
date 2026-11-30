package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting.Builder;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.PostInit;

public class I18nModule extends Module {
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   public final Setting<String> language = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("语言")).description("选择要加载的语言文件，修改后自动重载")).defaultValue("origin"))
               .supplier(I18nManager.INSTANCE::c)
               .onChanged(I18nManager.INSTANCE::b))
            .build()
      );
   private final Setting<Boolean> disableCustomFont = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("取消自定义字体"))
                  .description("勾选后, 在启动游戏后自动取消自定义字体"))
               .defaultValue(true))
            .build()
      );

   public I18nModule() {
      super(Const.category, "L国际化", "Lotus国际化, 支持国际化其他插件。(更新语言后需要重新打开GUI)");
   }

   @PostInit
   public static void a() {
      I18nManager.INSTANCE.a();
      Modules modules = Modules.get();

      for (Module module : modules.getAll()) {
         I18nManager.INSTANCE.a(module);
      }

      I18nManager.INSTANCE.a("config", Config.get().settings);
      I18nManager.INSTANCE.a("gui", GuiThemes.get().settings);
      I18nManager.INSTANCE.a("_ud", Hud.get().settings);
      Settings settings = PathManagers.get().getSettings().get();
      I18nManager.INSTANCE.a("baritone", settings);
      I18nModule i18nModule = (I18nModule)modules.get(I18nModule.class);
      if (i18nModule != null && (Boolean)i18nModule.disableCustomFont.get()) {
         Config.get().customFont.set(false);
      }
   }

   public WWidget getWidget(GuiTheme guiTheme) {
      WVerticalList wVerticalList = guiTheme.verticalList();
      WButton wButton = (WButton)wVerticalList.add(guiTheme.button("重新加载配置")).expandX().widget();
      wButton.action = () -> I18nManager.INSTANCE.a((String)this.language.get());
      WButton wButton2 = (WButton)wVerticalList.add(guiTheme.button("打开配置文件夹")).expandX().widget();
      wButton2.action = () -> LotusUtils.a(I18nManager.INSTANCE.d().toFile());
      return wVerticalList;
   }

   public void onActivate() {
      this.toggle();
   }
}
