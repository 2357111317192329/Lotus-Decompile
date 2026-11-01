package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.modules.i18n.I18nManager;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.XAnchor;
import meteordevelopment.meteorclient.systems.hud.YAnchor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value = Hud.class, remap = false)
public class HudMixin {
   public HudMixin() {
   }

   @Inject(
      method = "add(Lmeteordevelopment/meteorclient/systems/hud/HudElement;IILmeteordevelopment/meteorclient/systems/hud/XAnchor;Lmeteordevelopment/meteorclient/systems/hud/YAnchor;)V",
      at = @At("HEAD")
   )
   private void onAdd(HudElement var1, int var2, int var3, XAnchor var4, YAnchor var5, CallbackInfo var6) {
      I18nManager.INSTANCE.register(var1);
   }

   @Inject(method = "remove", at = @At("HEAD"))
   private void onRemove(HudElement var1, CallbackInfo var2) {
      I18nManager.INSTANCE.unregister(var1.settings);
   }
}
