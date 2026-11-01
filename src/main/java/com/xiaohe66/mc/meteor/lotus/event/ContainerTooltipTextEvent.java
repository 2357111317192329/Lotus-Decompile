package com.xiaohe66.mc.meteor.lotus.event;

public class ContainerTooltipTextEvent extends Event {
   private static final ContainerTooltipTextEvent INSTANCE = new ContainerTooltipTextEvent();

   public ContainerTooltipTextEvent() {
      super(Event.Stage.Pre);
   }

   public static ContainerTooltipTextEvent get() {
      INSTANCE.setCancelled(false);
      return INSTANCE;
   }
}
