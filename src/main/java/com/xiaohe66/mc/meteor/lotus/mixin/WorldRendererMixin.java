package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.WorldEntityRenderEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
   @Inject(method = "pushEntityRenders", at = @At("TAIL"))
   private void onPushEntityRenders(MatrixStack matrixStack, WorldRenderState worldRenderState, OrderedRenderCommandQueue orderedRenderCommandQueue, CallbackInfo callbackInfo) {
      MeteorClient.EVENT_BUS.post(WorldEntityRenderEvent.a(matrixStack, orderedRenderCommandQueue, worldRenderState.cameraRenderState.pos));
   }
}
