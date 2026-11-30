package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Module;

record ModuleTranslationEntry(Module module, String originalTitle, String originalDescription, String titleKey, String descKey) {
   public final String a() { return toString(); }
   public Module b() { return module; }
   public String c() { return originalTitle; }
   public String d() { return originalDescription; }
   public String e() { return titleKey; }
   public String f() { return descKey; }
}
