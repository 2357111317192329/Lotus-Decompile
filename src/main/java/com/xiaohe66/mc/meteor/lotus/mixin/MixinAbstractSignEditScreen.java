package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HeOpenScreenEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignEditScreen.class)
public abstract class MixinAbstractSignEditScreen extends Screen {
   @Shadow
   private SignText text;
   @Shadow
   @Final
   private String[] messages;

   protected MixinAbstractSignEditScreen(Text text2) {
      super(text2);
   }

   @Inject(method = "init", at = @At("RETURN"))
   private void preventGuiOpen(CallbackInfo callbackInfo) {
      MinecraftClient client = MinecraftClient.getInstance();
      HeOpenScreenEvent event = HeOpenScreenEvent.a(client.currentScreen);
      MeteorClient.EVENT_BUS.post(event);
      if (event.a() != null) {
         this.text = event.a();

         for (int index = 0; index < this.messages.length; index++) {
            this.messages[index] = this.text.getMessage(index, false).getString();
         }
      }
   }
}
