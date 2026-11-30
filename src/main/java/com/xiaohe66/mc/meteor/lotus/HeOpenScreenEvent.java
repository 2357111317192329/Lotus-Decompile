package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.block.entity.SignText;
import net.minecraft.client.gui.screen.Screen;

public class HeOpenScreenEvent extends Event {
   private static final HeOpenScreenEvent b = new HeOpenScreenEvent();
   public Screen screen;
   private SignText signText;

   public HeOpenScreenEvent() {
      super(EventPhase.b);
   }

   public SignText a() {
      return this.signText;
   }

   public void a(SignText signText) {
      this.signText = signText;
   }

   public static HeOpenScreenEvent a(Screen screen2) {
      b.signText = null;
      b.a(false);
      b.screen = screen2;
      return b;
   }
}
