package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

public class WorldEntityRenderEvent extends Event {
   private static final WorldEntityRenderEvent INSTANCE = new WorldEntityRenderEvent();
   private MatrixStack matrixStack;
   private OrderedRenderCommandQueue orderedRenderCommandQueue;
   private Vec3d position;

   public WorldEntityRenderEvent() {
      super(EventPhase.b);
   }

   public static WorldEntityRenderEvent a(MatrixStack matrixStack2, OrderedRenderCommandQueue orderedRenderCommandQueue2, Vec3d position2) {
      INSTANCE.matrixStack = matrixStack2;
      INSTANCE.orderedRenderCommandQueue = orderedRenderCommandQueue2;
      INSTANCE.position = position2;
      return INSTANCE;
   }

   public MatrixStack a() {
      return this.matrixStack;
   }

   public OrderedRenderCommandQueue b() {
      return this.orderedRenderCommandQueue;
   }

   public Vec3d c() {
      return this.position;
   }
}
