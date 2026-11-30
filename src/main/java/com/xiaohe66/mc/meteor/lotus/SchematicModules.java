package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Modules;

public class SchematicModules {
   private SchematicModules() {
   }

   public static void a(Modules modules) {
      modules.add(new Printer());
   }
}
