package com.xiaohe66.mc.meteor.lotus;

public class ScreenCloseEvent extends Event {
   private static final ScreenCloseEvent a = new ScreenCloseEvent();

   public static ScreenCloseEvent a() {
      return a;
   }

   public ScreenCloseEvent() {
      super(EventPhase.a);
   }
}
