package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xiaohe66.mc.meteor.lotus.event.WorldEntityRenderEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void onPushEntityRenders(PoseStack matrices, LevelRenderState worldRenderState, SubmitNodeCollector renderQueue, CallbackInfo ci) {
        MeteorClient.EVENT_BUS.post(WorldEntityRenderEvent.get(matrices, renderQueue, worldRenderState.cameraRenderState.pos));
    }
}
