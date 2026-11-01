package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import com.xiaohe66.mc.meteor.lotus.event.WorldEntityRenderEvent;
import meteordevelopment.meteorclient.MeteorClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
   public WorldRendererMixin() {
   }

   @Inject(method = "pushEntityRenders", at = @At("TAIL"))
   private void onPushEntityRenders(MatrixStack var1, WorldRenderState var2, OrderedRenderCommandQueue var3, CallbackInfo var4) {
      MeteorClient.EVENT_BUS.post(WorldEntityRenderEvent.get(var1, var3, var2.cameraRenderState.pos));
   }
}
