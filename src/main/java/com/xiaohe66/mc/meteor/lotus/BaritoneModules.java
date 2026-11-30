package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Modules;

public class BaritoneModules {
   private BaritoneModules() {
   }

   public static void a(Modules modules) {
      modules.add(new AutoClearUp());
      modules.add(new AutoKit());
      modules.add(new VillagerBookRoller());
      modules.add(new VillagerTrader());
   }
}
