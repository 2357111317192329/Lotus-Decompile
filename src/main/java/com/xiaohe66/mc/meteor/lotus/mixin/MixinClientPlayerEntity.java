package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.authlib.GameProfile;
import com.xiaohe66.mc.meteor.lotus.MoveEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerEntity extends AbstractClientPlayerEntity {
   public MixinClientPlayerEntity(ClientWorld clientWorld, GameProfile gameProfile) {
      super(clientWorld, gameProfile);
   }

   @Inject(
      method = "move",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V"
      ),
      cancellable = true
   )
   public void onMoveHook(MovementType movementType, Vec3d position, CallbackInfo callbackInfo) {
      MoveEvent event = new MoveEvent(position.x, position.y, position.z);
      MeteorClient.EVENT_BUS.post(event);
      callbackInfo.cancel();
      if (!event.g()) {
         super.move(movementType, new Vec3d(event.a(), event.b(), event.c()));
      }
   }
}
