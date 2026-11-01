package com.xiaohe66.mc.meteor.lotus.modules.i18n;

import com.xiaohe66.mc.meteor.lotus.mixin.ModuleAccessor;
import com.xiaohe66.mc.meteor.lotus.mixin.SettingAccessor;
import com.xiaohe66.mc.meteor.lotus.modules.I18nModule;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.MeteorModUtils;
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
   private static final Logger log = LoggerFactory.getLogger(I18nManager.class);
   public static final I18nManager INSTANCE = new I18nManager();
   private static final String ORIGIN_FILE_NAME = "Lotus-i18n-origin.properties";
   private static final String LANG_FILE_PREFIX = "Lotus-i18n-";
   private static final String MISSING_FILE_NAME = "Lotus-i18n-missing.properties";
   private static final String MISSING_LOTUS_FILE_NAME = "Lotus-i18n-missing_lotus.properties";
   private final Properties originTexts = new Properties();
   private final Properties translations = new Properties();
   private final List<I18nManager.ModuleTranslationEntry> moduleTranslationEntries = new ArrayList<>();
   private final Map<Setting<?>, I18nManager.SettingTranslationEntry> settingTranslationEntries = new HashMap<>();
   private String currentLanguage;

   private I18nManager() {
      this.ensureDirectory();
   }

   public void init() {
      I18nModule var1 = Modules.get().get(I18nModule.class);
      this.currentLanguage = var1.language.get();
      this.applyLanguage(this.currentLanguage);
   }

   public void register(HudElement hudElement) {
      HudElementInfo var2 = hudElement.info;
      if (var2.group == Hud.GROUP) {
         String var3 = "hud-" + var2.name;
         INSTANCE.register(var3, hudElement.settings);
      }
   }

   public void register(Module var1) {
      if (!StringUtils.isBlank(var1.name)) {
         String var2 = MeteorModUtils.getModId(var1.addon);
         String var3 = this.buildKey(var2, var1.name);
         String var4 = this.buildDescriptionKey(var2, var1.name);
         String var5 = var1.title == null ? "" : var1.title;
         String var6 = var1.description == null ? "" : var1.description;
         this.originTexts.setProperty(var3, var5);
         this.originTexts.setProperty(var4, var6);
         this.moduleTranslationEntries.add(new I18nManager.ModuleTranslationEntry(var1, var5, var6, var3, var4));
         this.applyModuleTranslation(var1, var3, var4, var5, var6);
         this.register(var3, var1.settings);
      }
   }

   public void register(String var1, Settings var2) {
      for (SettingGroup var4 : var2) {
         for (Setting var6 : var4) {
            this.register(var1, var6);
         }
      }
   }

   public void register(String var1, Setting<?> var2) {
      if (!StringUtils.isBlank(var2.name)) {
         String var3 = this.buildKey(var1, var2.name);
         String var4 = this.buildDescriptionKey(var1, var2.name);
         String var5 = var2.title == null ? "" : var2.title;
         String var6 = var2.description == null ? "" : var2.description;
         this.originTexts.setProperty(var3, var5);
         this.originTexts.setProperty(var4, var6);
         this.settingTranslationEntries.put(var2, new I18nManager.SettingTranslationEntry(var2, var5, var6, var3, var4));
         this.applySettingTranslation(var2, var3, var4, var5, var6);
      }
   }

   public void unregister(Settings settings) {
      for (SettingGroup var3 : settings) {
         for (Setting var5 : var3) {
            this.settingTranslationEntries.remove(var5);
         }
      }
   }

   private void applyModuleTranslation(Module module, String titleKey, String descriptionKey, String title, String description) {
      String var6 = this.translate(titleKey, title);
      String var7 = this.translate(descriptionKey, description);
      ((ModuleAccessor)module).setTitle(var6);
      ((ModuleAccessor)module).setDescription(var7);
   }

   private void applySettingTranslation(Setting<?> setting, String titleKey, String descriptionKey, String title, String description) {
      String var6 = this.translate(titleKey, title);
      String var7 = this.translate(descriptionKey, description);
      ((SettingAccessor)setting).setTitle(var6);
      ((SettingAccessor)setting).setDescription(var7);
   }

   private String translate(String key, String defaultValue) {
      return "origin".equals(this.currentLanguage) ? defaultValue : this.translations.getProperty(key, defaultValue);
   }

   public void applyLanguage(String language) {
      this.loadTranslations(language);
      this.applyTranslations(language);
   }

   public void applyTranslations(String language) {
      this.currentLanguage = language;

      for (I18nManager.ModuleTranslationEntry var3 : this.moduleTranslationEntries) {
         this.applyModuleTranslation(var3.module, var3.titleKey, var3.descKey, var3.originalTitle, var3.originalDescription);
      }

      for (I18nManager.SettingTranslationEntry var5 : this.settingTranslationEntries.values()) {
         this.applySettingTranslation(var5.setting, var5.titleKey, var5.descKey, var5.originalTitle, var5.originalDescription);
      }

      ChatUtils.info("重载[" + language + "]结束, 请关闭界面重新打开");
      this.exportMissingFiles(language);
   }

   private void loadTranslations(String language) {
      this.translations.clear();
      if ("origin".equals(language)) {
         this.translations.putAll(this.originTexts);
      } else {
         int var2 = 0;

         try (Stream<Path> var3 = Files.list(this.getI18nDir())) {
            for (Path var6 : var3.filter(
                  var1 -> {
                     String var2x = var1.getFileName().toString();
                     return !"Lotus-i18n-origin.properties".equals(var2x)
                        && !"Lotus-i18n-missing.properties".equals(var2x)
                        && var2x.startsWith("Lotus-i18n-")
                        && var2x.endsWith("-" + language + ".properties");
                  }
               )
               .sorted()
               .toList()) {
               try (BufferedReader var7 = Files.newBufferedReader(var6, StandardCharsets.UTF_8)) {
                  Properties var8 = new Properties();
                  var8.load(var7);
                  this.translations.putAll(var8);
                  var2++;
                  log.info("Loaded translations from {}", var6.getFileName());
               } catch (IOException var13) {
                  log.error("Failed to load language file: {}", var6, var13);
               }
            }
         } catch (IOException var15) {
            log.error("Failed to scan language files", var15);
         }

         if (var2 == 0) {
            ChatUtils.warning("语言文件不存在,[" + language + "]");
         }
      }
   }

   public void exportOriginFile() {
      Path var1 = this.getI18nDir().resolve("Lotus-i18n-origin.properties");

      try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
         this.originTexts.store(var2, "Original texts");
         log.info("Exported origin file: {}", var1.getFileName());
      } catch (IOException var7) {
         log.error("Failed to export origin file: {}", var1, var7);
      }

      this.exportMissingFiles(this.currentLanguage);
   }

   public void exportMissingFiles(String language) {
      if (!"origin".equals(language)) {
         Properties var2 = new Properties();
         Properties var3 = new Properties();

         for (String var5 : this.originTexts.stringPropertyNames()) {
            if (!this.translations.containsKey(var5)) {
               if (var5.startsWith("lotus")) {
                  var3.setProperty(var5, this.originTexts.getProperty(var5));
               } else {
                  var2.setProperty(var5, this.originTexts.getProperty(var5));
               }
            }
         }

         Path var15 = this.getI18nDir().resolve("Lotus-i18n-missing.properties");

         try (BufferedWriter var16 = Files.newBufferedWriter(var15, StandardCharsets.UTF_8)) {
            var2.store(var16, "Missing translations for " + language);
            log.info("Exported missing file: {}, count: {}", var15.getFileName(), var2.size());
         } catch (IOException var14) {
            log.error("Failed to export missing file: {}", var15, var14);
         }

         Path var17 = this.getI18nDir().resolve("Lotus-i18n-missing_lotus.properties");

         try (BufferedWriter var6 = Files.newBufferedWriter(var17, StandardCharsets.UTF_8)) {
            var3.store(var6, "Missing Lotus translations for " + language);
            log.info("Exported missing Lotus file: {}, count: {}", var17.getFileName(), var3.size());
         } catch (IOException var12) {
            log.error("Failed to export missing Lotus file: {}", var17, var12);
         }
      }
   }

   public String[] getLanguages() {
      List<String> var1 = new ArrayList<>();

      try (Stream<Path> var2 = Files.list(this.getI18nDir())) {
         var2.forEach(var8 -> {
            String var2x = var8.getFileName().toString();
            if (var2x.startsWith("Lotus-i18n-") && var2x.endsWith(".properties") && !var2x.equals("Lotus-i18n-origin.properties")) {
               String var3 = var2x.substring("Lotus-i18n-".length());
               String var4 = var3.substring(0, var3.length() - 11);
               int var5 = var4.lastIndexOf(45);
               if (var5 > 0) {
                  String var6 = var4.substring(var5 + 1);
                  if (!var1.contains(var6)) {
                     var1.add(var6);
                  }
               }
            }
         });
      } catch (IOException var7) {
         log.error("Failed to scan language files", var7);
      }

      if (!var1.contains("origin")) {
         var1.add("origin");
      }

      return var1.toArray(new String[0]);
   }

   public String buildKey(String prefix, String name) {
      return prefix + "_" + name;
   }

   public String buildDescriptionKey(String prefix, String name) {
      return prefix + "_" + name + "_d";
   }

   public Path getI18nDir() {
      return Const.LOTUS_DIR.resolve("i18n");
   }

   private void ensureDirectory() {
      try {
         Files.createDirectories(this.getI18nDir());
      } catch (IOException var2) {
         log.error("Failed to create Lotus directory", var2);
      }
   }

   record ModuleTranslationEntry(Module module, String originalTitle, String originalDescription, String titleKey, String descKey) {
   }

   record SettingTranslationEntry(Setting setting, String originalTitle, String originalDescription, String titleKey, String descKey) {
   }
}
