package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import com.xiaohe66.mc.meteor.lotus.event.KeyboardInputTickEvent;
import meteordevelopment.meteorclient.MeteorClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(KeyboardInput.class)
public abstract class MixinKeyboardInput extends Input {
   public MixinKeyboardInput() {
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void isPressed(CallbackInfo var1) {
      KeyboardInputTickEvent var2 = new KeyboardInputTickEvent();
      var2.setPlayerInput(this.playerInput);
      MeteorClient.EVENT_BUS.post(var2);
      this.playerInput = var2.getPlayerInput();
   }
}
