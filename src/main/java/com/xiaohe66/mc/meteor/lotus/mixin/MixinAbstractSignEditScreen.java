package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.block.entity.SignText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.text.Text;
import com.xiaohe66.mc.meteor.lotus.event.HeOpenScreenEvent;
import meteordevelopment.meteorclient.MeteorClient;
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

   protected MixinAbstractSignEditScreen(Text var1) {
      super(var1);
   }

   @Inject(method = "init", at = @At("RETURN"))
   private void preventGuiOpen(CallbackInfo var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      HeOpenScreenEvent var3 = HeOpenScreenEvent.get(var2.currentScreen);
      MeteorClient.EVENT_BUS.post(var3);
      if (var3.getSignText() != null) {
         this.text = var3.getSignText();

         for (int var4 = 0; var4 < this.messages.length; var4++) {
            this.messages[var4] = this.text.getMessage(var4, false).getString();
         }
      }
   }
}
