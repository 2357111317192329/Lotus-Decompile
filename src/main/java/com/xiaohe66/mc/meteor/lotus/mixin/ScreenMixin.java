package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ScreenRenderEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
   @Inject(method = "render", at = @At("RETURN"))
   private void onRender(DrawContext drawContext, int number, int number2, float floatValue, CallbackInfo callbackInfo) {
      Screen screen = (Screen)(Object)this;
      MeteorClient.EVENT_BUS.post(ScreenRenderEvent.a(drawContext, screen.getTextRenderer(), number, number2));
   }
}
