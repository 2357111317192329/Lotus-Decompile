package com.xiaohe66.mc.meteor.lotus.mixin;

import meteordevelopment.meteorclient.renderer.text.VanillaTextRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(value = VanillaTextRenderer.class, remap = false)
public class VanillaTextRendererMixin {
   @Shadow
   public boolean scaleIndividually;

   public VanillaTextRendererMixin() {
   }

   @Inject(method = "render", at = @At("HEAD"))
   public void render(String var1, double var2, double var4, Color var6, boolean var7, CallbackInfoReturnable<Double> var8) {
      this.scaleIndividually = true;
   }
}
