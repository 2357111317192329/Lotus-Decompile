package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import com.xiaohe66.mc.meteor.lotus.event.StorageFinderEvent;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.world.StashFinder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;


@Mixin(value = StashFinder.class, remap = false)
public class MixinStashFinder {
   @Shadow
   @Final
   private Setting<List<BlockEntityType<?>>> storageBlocks;
   @Unique
   private BlockEntity blockEntity;

   public MixinStashFinder() {
   }

   @Redirect(method = "onChunkData", at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z"))
   private boolean isStorage(List<?> var1, Object var2) {
      boolean var3 = this.storageBlocks.get().contains(var2);
      if (var3) {
         StorageFinderEvent var4 = StorageFinderEvent.get(this.blockEntity);
         MeteorClient.EVENT_BUS.post(var4);
         if (var4.isCancel()) {
            var3 = false;
         }
      }

      return var3;
   }

   @ModifyVariable(method = "onChunkData", at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z", shift = Shift.BEFORE))
   private BlockEntity captureBlockEntity(BlockEntity var1) {
      this.blockEntity = var1;
      return var1;
   }
}
