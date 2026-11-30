package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.mixin.ModuleAccessor;
import com.xiaohe66.mc.meteor.lotus.mixin.SettingAccessor;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class I18nManager {
   private static final Logger LOGGER = LoggerFactory.getLogger(I18nManager.class);
   public static final I18nManager INSTANCE = new I18nManager();
   private static final String ORIGINAL_TRANSLATION_FILE = "Lotus-i18n-origin.properties";
   private static final String TRANSLATION_FILE_PREFIX = "Lotus-i18n-";
   private static final String MISSING_TRANSLATION_FILE = "Lotus-i18n-missing.properties";
   private static final String MISSING_LOTUS_TRANSLATION_FILE = "Lotus-i18n-missing_lotus.properties";
   private final Properties properties = new Properties();
   private final Properties properties2 = new Properties();
   private final List<ModuleTranslationEntry> moduleTranslationEntryList = new ArrayList<>();
   private final Map<Setting<?>, SettingTranslationEntry> settingTranslationEntryBySetting = new HashMap<>();
   private String currentLanguage;

   private I18nManager() {
      this.e();
   }

   public void a() {
      I18nModule i18nModule = (I18nModule)Modules.get().get(I18nModule.class);
      this.currentLanguage = (String)i18nModule.language.get();
      this.a(this.currentLanguage);
   }

   public void a(HudElement hudElement) {
      HudElementInfo hudElementInfo = hudElement.info;
      if (hudElementInfo.group == Hud.GROUP) {
         String text = "hud-" + hudElementInfo.name;
         INSTANCE.a(text, hudElement.settings);
      }
   }

   public void a(Module module) {
      if (!StringUtils.isBlank(module.name)) {
         String text = MeteorModUtils.a(module.addon);
         String text2 = this.a(text, module.name);
         String text3 = this.b(text, module.name);
         String text4 = module.title == null ? "" : module.title;
         String text5 = module.description == null ? "" : module.description;
         this.properties.setProperty(text2, text4);
         this.properties.setProperty(text3, text5);
         this.moduleTranslationEntryList.add(new ModuleTranslationEntry(module, text4, text5, text2, text3));
         this.a(module, text2, text3, text4, text5);
         this.a(text2, module.settings);
      }
   }

   public void a(String text, Settings settings) {
      for (SettingGroup settingGroup : settings) {
         for (Setting setting : settingGroup) {
            this.a(text, setting);
         }
      }
   }

   public void a(String text, Setting<?> setting) {
      if (!StringUtils.isBlank(setting.name)) {
         String text2 = this.a(text, setting.name);
         String text3 = this.b(text, setting.name);
         String text4 = setting.title == null ? "" : setting.title;
         String text5 = setting.description == null ? "" : setting.description;
         this.properties.setProperty(text2, text4);
         this.properties.setProperty(text3, text5);
         this.settingTranslationEntryBySetting.put(setting, new SettingTranslationEntry(setting, text4, text5, text2, text3));
         this.a(setting, text2, text3, text4, text5);
      }
   }

   public void a(Settings settings) {
      for (SettingGroup settingGroup : settings) {
         for (Setting setting : settingGroup) {
            this.settingTranslationEntryBySetting.remove(setting);
         }
      }
   }

   private void a(Module module, String text, String text2, String text3, String text4) {
      String text5 = this.c(text, text3);
      String text6 = this.c(text2, text4);
      ((ModuleAccessor)module).setTitle(text5);
      ((ModuleAccessor)module).setDescription(text6);
   }

   private void a(Setting<?> setting, String text, String text2, String text3, String text4) {
      String text5 = this.c(text, text3);
      String text6 = this.c(text2, text4);
      ((SettingAccessor)setting).setTitle(text5);
      ((SettingAccessor)setting).setDescription(text6);
   }

   private String c(String text, String text2) {
      return "origin".equals(this.currentLanguage) ? text2 : this.properties2.getProperty(text, text2);
   }

   public void a(String text) {
      this.d(text);
      this.b(text);
   }

   public void b(String currentLanguage) {
      this.currentLanguage = currentLanguage;

      for (ModuleTranslationEntry moduleTranslationEntry : this.moduleTranslationEntryList) {
         this.a(moduleTranslationEntry.module(), moduleTranslationEntry.titleKey(), moduleTranslationEntry.descKey(), moduleTranslationEntry.originalTitle(), moduleTranslationEntry.originalDescription());
      }

      for (SettingTranslationEntry settingTranslationEntry : this.settingTranslationEntryBySetting.values()) {
         this.a(settingTranslationEntry.setting(), settingTranslationEntry.titleKey(), settingTranslationEntry.descKey(), settingTranslationEntry.originalTitle(), settingTranslationEntry.originalDescription());
      }

      ChatUtils.info("重载[" + currentLanguage + "]结束, 请关闭界面重新打开", new Object[0]);
      this.c(currentLanguage);
   }

   private void d(String text) {
      this.properties2.clear();
      if ("origin".equals(text)) {
         this.properties2.putAll(this.properties);
      } else {
         int index = 0;

         try (Stream<Path> pathList = Files.list(this.d())) {
            for (Path path : pathList.filter(
                  path2 -> {
                     String text2 = path2.getFileName().toString();
                     return !"Lotus-i18n-origin.properties".equals(text2)
                        && !"Lotus-i18n-missing.properties".equals(text2)
                        && text2.startsWith("Lotus-i18n-")
                        && text2.endsWith("-" + text + ".properties");
                  }
               )
               .sorted()
               .toList()) {
               try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                  Properties properties3 = new Properties();
                  properties3.load(bufferedReader);
                  this.properties2.putAll(properties3);
                  index++;
                  LOGGER.info("Loaded translations from {}", path.getFileName());
               } catch (IOException ioException) {
                  LOGGER.error("Failed to load language file: {}", path, ioException);
               }
            }
         } catch (IOException ioException2) {
            LOGGER.error("Failed to scan language files", ioException2);
         }

         if (index == 0) {
            ChatUtils.warning("语言文件不存在,[" + text + "]", new Object[0]);
         }
      }
   }

   public void b() {
      Path path = this.d().resolve("Lotus-i18n-origin.properties");

      try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
         this.properties.store(bufferedWriter, "Original texts");
         LOGGER.info("Exported origin file: {}", path.getFileName());
      } catch (IOException ioException) {
         LOGGER.error("Failed to export origin file: {}", path, ioException);
      }

      this.c(this.currentLanguage);
   }

   public void c(String text) {
      if (!"origin".equals(text)) {
         Properties properties3 = new Properties();
         Properties properties4 = new Properties();

         for (String text2 : this.properties.stringPropertyNames()) {
            if (!this.properties2.containsKey(text2)) {
               if (text2.startsWith("lotus")) {
                  properties4.setProperty(text2, this.properties.getProperty(text2));
               } else {
                  properties3.setProperty(text2, this.properties.getProperty(text2));
               }
            }
         }

         Path path = this.d().resolve("Lotus-i18n-missing.properties");

         try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            properties3.store(bufferedWriter, "Missing translations for " + text);
            LOGGER.info("Exported missing file: {}, count: {}", path.getFileName(), properties3.size());
         } catch (IOException ioException) {
            LOGGER.error("Failed to export missing file: {}", path, ioException);
         }

         Path path2 = this.d().resolve("Lotus-i18n-missing_lotus.properties");

         try (BufferedWriter bufferedWriter2 = Files.newBufferedWriter(path2, StandardCharsets.UTF_8)) {
            properties4.store(bufferedWriter2, "Missing Lotus translations for " + text);
            LOGGER.info("Exported missing Lotus file: {}, count: {}", path2.getFileName(), properties4.size());
         } catch (IOException ioException2) {
            LOGGER.error("Failed to export missing Lotus file: {}", path2, ioException2);
         }
      }
   }

   public String[] c() {
      ArrayList<String> texts = new ArrayList<>();

      try (Stream<Path> pathList = Files.list(this.d())) {
         pathList.forEach(path -> {
            String text = path.getFileName().toString();
            if (text.startsWith("Lotus-i18n-") && text.endsWith(".properties") && !text.equals("Lotus-i18n-origin.properties")) {
               String text2 = text.substring("Lotus-i18n-".length());
               String text3 = text2.substring(0, text2.length() - 11);
               int number = text3.lastIndexOf(45);
               if (number > 0) {
                  String text4 = text3.substring(number + 1);
                  if (!texts.contains(text4)) {
                     texts.add(text4);
                  }
               }
            }
         });
      } catch (IOException ioException) {
         LOGGER.error("Failed to scan language files", ioException);
      }

      if (!texts.contains("origin")) {
         texts.add("origin");
      }

      return texts.toArray(new String[0]);
   }

   public String a(String text, String text2) {
      return text + "_" + text2;
   }

   public String b(String text, String text2) {
      return text + "_" + text2 + "_d";
   }

   public Path d() {
      return Const.path.resolve("i18n");
   }

   private void e() {
      try {
         Files.createDirectories(this.d());
      } catch (IOException ioException) {
         LOGGER.error("Failed to create Lotus directory", ioException);
      }
   }
}
