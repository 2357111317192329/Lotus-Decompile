package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.Setting;

record SettingTranslationEntry(Setting<?> setting, String originalTitle, String originalDescription, String titleKey, String descKey) {
   public final String a() { return toString(); }
   public Setting<?> b() { return setting; }
   public String c() { return originalTitle; }
   public String d() { return originalDescription; }
   public String e() { return titleKey; }
   public String f() { return descKey; }
}
