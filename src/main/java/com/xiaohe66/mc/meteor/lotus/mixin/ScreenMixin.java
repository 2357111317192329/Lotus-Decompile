package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import com.xiaohe66.mc.meteor.lotus.event.ScreenRenderEvent;
import meteordevelopment.meteorclient.MeteorClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(Screen.class)
public class ScreenMixin {
   public ScreenMixin() {
   }

   @Inject(method = "render", at = @At("RETURN"))
   private void onRender(DrawContext var1, int var2, int var3, float var4, CallbackInfo var5) {
      Screen var6 = (Screen)(Object)this;
      MeteorClient.EVENT_BUS.post(ScreenRenderEvent.get(var1, var6.getTextRenderer(), var2, var3));
   }
}
