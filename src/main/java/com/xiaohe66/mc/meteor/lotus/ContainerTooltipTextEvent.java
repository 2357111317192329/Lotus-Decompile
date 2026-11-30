package com.xiaohe66.mc.meteor.lotus;

public class ContainerTooltipTextEvent extends Event {
   private static final ContainerTooltipTextEvent a = new ContainerTooltipTextEvent();

   public ContainerTooltipTextEvent() {
      super(EventPhase.a);
   }

   public static ContainerTooltipTextEvent a() {
      a.a(false);
      return a;
   }
}
