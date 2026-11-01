package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.event.WorldEntityRenderEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.PosUtils;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.settings.Setting;

public class ContainerMarkRenderer {
   private final Setting<Double> markScale;
   private final Setting<Integer> markDistance;
   private final Setting<Boolean> persistCache;
   private final Map<BlockPos, StorageWarp> markMap = new HashMap<>();
   private final Map<DoublePos, StorageWarp> doubleMarkMap = new HashMap<>();
   private final Map<ItemBo, ItemRenderState> itemRenderStateMap = new HashMap<>();
   private BlockPos currentContainerPos;
   private BlockPos lastInteractPos;
   private long lastInteractTime = -1L;
   private int lastSyncId = -1;
   private int lastRevision = -1;

   public ContainerMarkRenderer(Setting<Double> markScale, Setting<Integer> markDistance, Setting<Boolean> persistCache) {
      this.markScale = markScale;
      this.markDistance = markDistance;
      this.persistCache = persistCache;
   }

   public Map<BlockPos, StorageWarp> getMarkMap() {
      return this.markMap;
   }

   public Map<DoublePos, StorageWarp> getDoubleMarkMap() {
      return this.doubleMarkMap;
   }

   public void cache() {
      if (this.persistCache.get() && MeteorClient.mc.world != null) {
         if (!this.markMap.isEmpty() || !this.doubleMarkMap.isEmpty()) {
            String var1 = LotusUtils.getServerId();
            String var2 = LotusUtils.getWorldId();
            ContainerMarkStateManager.save(var1, var2, this.markMap, this.doubleMarkMap, MeteorClient.mc.world.getRegistryManager());
         }
      }
   }

   public void loadCache() {
      if (this.persistCache.get()) {
         String var1 = LotusUtils.getServerId();
         String var2 = LotusUtils.getWorldId();
         ContainerMarkStateManager.load(var1, var2, this.markMap, this.doubleMarkMap, MeteorClient.mc.world.getRegistryManager());
      }
   }

   public void deleteCache() {
      String var1 = LotusUtils.getServerId();
      String var2 = LotusUtils.getWorldId();
      ContainerMarkStateManager.delete(var1, var2);
   }

   public void onInteractBlock(InteractBlockEvent event) {
      BlockPos var2 = event.result.getBlockPos();
      if (HeBlockUtils.hasBlockEntity(var2)) {
         this.lastInteractPos = var2.toImmutable();
         this.lastInteractTime = MeteorClient.mc.world == null ? -1L : MeteorClient.mc.world.getTime();
      } else {
         this.lastInteractPos = null;
      }
   }

   public void onOpenScreen(OpenScreenEvent event) {
      if (event.screen instanceof HandledScreen var2) {
         if (var2.getScreenHandler() instanceof PlayerScreenHandler || var2.getScreenHandler() instanceof CreativeInventoryScreen.CreativeScreenHandler) {
            this.reset();
            return;
         }

         BlockPos var4 = this.findContainerPos();
         if (var4 != null) {
            this.currentContainerPos = var4.toImmutable();
            this.lastSyncId = -1;
         }
      }
   }

   private BlockPos findContainerPos() {
      if (this.lastInteractPos != null
         && MeteorClient.mc.world != null
         && MeteorClient.mc.world.getTime() - this.lastInteractTime <= 5L
         && HeBlockUtils.hasBlockEntity(this.lastInteractPos)) {
         return this.lastInteractPos;
      }

      if (MeteorClient.mc.crosshairTarget instanceof BlockHitResult var1) {
         BlockPos var3 = var1.getBlockPos();
         if (HeBlockUtils.hasBlockEntity(var3)) {
            return var3;
         }
      }

      return null;
   }

   public void open() {
      if (!(MeteorClient.mc.currentScreen instanceof HandledScreen)) {
         this.reset();
      }
   }

   private void reset() {
      this.currentContainerPos = null;
      this.lastInteractPos = null;
      this.lastSyncId = -1;
      this.lastRevision = -1;
   }

   public void update(ScreenHandler menu) {
      if (this.currentContainerPos != null) {
         if (menu.syncId != this.lastSyncId || menu.getRevision() != this.lastRevision) {
            this.lastSyncId = menu.syncId;
            this.lastRevision = menu.getRevision();
            int var2 = HeInvUtils.getScreenMainSize();
            ItemStack[] var3 = new ItemStack[var2];

            for (int var4 = 0; var4 < var2; var4++) {
               ItemStack var5 = menu.getSlot(var4).getStack();
               var3[var4] = var5 == null ? ItemStack.EMPTY : var5;
            }

            StorageWarp var7 = new StorageWarp(var3);
            List var8 = PosUtils.getChestPositions(this.currentContainerPos);
            if (var8.size() > 1) {
               DoublePos var6 = new DoublePos((BlockPos)var8.get(0), (BlockPos)var8.get(1));
               this.doubleMarkMap.put(var6, var7);
            } else {
               this.markMap.put((BlockPos)var8.getFirst(), var7);
            }
         }
      }
   }

   public void renderWorld(WorldEntityRenderEvent event) {
      this.renderSingleMarks(event);
      this.renderDoubleMarks(event);
   }

   private void renderSingleMarks(WorldEntityRenderEvent event) {
      Vec3d var2 = event.getPos();
      this.markMap.entrySet().removeIf(var0 -> {
         BlockPos var1 = var0.getKey();
         return !HeBlockUtils.hasBlockEntity(var1);
      });

      for (Entry var4 : this.markMap.entrySet()) {
         BlockPos var5 = (BlockPos)var4.getKey();
         StorageWarp var6 = (StorageWarp)var4.getValue();
         Direction var7 = this.findBestDirection(var5, var2);
         this.renderMark(event, var5, var7, var2, var6);
      }
   }

   private void renderDoubleMarks(WorldEntityRenderEvent event) {
      Vec3d var2 = event.getPos();
      this.doubleMarkMap.entrySet().removeIf(var0 -> {
         DoublePos var1 = var0.getKey();
         return !HeBlockUtils.hasBlockEntity(var1.getPos1()) || !HeBlockUtils.hasBlockEntity(var1.getPos2());
      });

      for (Entry var4 : this.doubleMarkMap.entrySet()) {
         DoublePos var5 = (DoublePos)var4.getKey();
         StorageWarp var6 = (StorageWarp)var4.getValue();
         Direction var7 = null;
         BlockPos var8 = null;
         double var9 = -1.7976931348623157E308;

         for (BlockPos var12 : Arrays.asList(var5.getPos1(), var5.getPos2())) {
            Vec3d var13 = new Vec3d(var12.getX() + 0.5, var12.getY() + 0.5, var12.getZ() + 0.5);

            for (Direction var17 : Direction.values()) {
               double var18 = this.getDirectionScore(var13, var2, var17);
               if (var18 > 0.0 && var18 > var9 && !this.isDirectionBlocked(var12, var17)) {
                  var9 = var18;
                  var7 = var17;
                  var8 = var12;
               }
            }
         }

         if (var7 != null) {
            this.renderMark(event, var8, var7, var2, var6);
         }
      }
   }

   private void renderMark(WorldEntityRenderEvent event, BlockPos blockPos, Direction clickDirection, Vec3d cameraPos, StorageWarp storageWarp) {
      Vec3d var6 = this.getFaceMarkPos(blockPos, clickDirection);
      double var7 = cameraPos.distanceTo(var6);
      if (!(var7 > this.markDistance.get().intValue())) {
         ItemBo var9 = storageWarp.getBestItem();
         ItemStack var11 = null;
         ItemStack var10;
         if (var9 == null) {
            var10 = Items.BARRIER.getDefaultStack();
         } else if (HeItemUtils.isShulkerBox(var9.getItem())) {
            var10 = var9.getItem().getDefaultStack();
            ItemStack var12 = storageWarp.getStack();
            if (!var12.isEmpty()) {
               var11 = var12;
            }
         } else {
            var10 = storageWarp.getStack();
         }

         MatrixStack var19 = event.getMatrixStack();
         var19.push();
         var19.translate(var6.x - cameraPos.x, var6.y - cameraPos.y, var6.z - cameraPos.z);
         float var13;
         float var14;
         if (clickDirection.getAxis().isHorizontal()) {
            var13 = 0.0F;
            var14 = 180.0F - clickDirection.getPositiveHorizontalDegrees();
         } else {
            var13 = -90 * clickDirection.getDirection().offset();
            var14 = 180.0F;
         }

         var19.multiply(RotationAxis.POSITIVE_X.rotationDegrees(var13));
         var19.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(var14));
         int var15 = WorldRenderer.getLightmapCoordinates(MeteorClient.mc.world, blockPos.offset(clickDirection));
         float var16 = this.markScale.get().floatValue();
         float var17 = var16 * 0.5F;
         if (var11 != null) {
            float var18 = var16 * 0.8F;
            this.renderItemIcon(event, var19, var10, var15, var18);
            var19.translate(0.0, 0.0, -0.25 * var18);
            this.renderItemIcon(event, var19, var11, var15, var17 * 0.6F);
         } else {
            this.renderItemIcon(event, var19, var10, var15, var17);
         }

         var19.pop();
      }
   }

   private void renderItemIcon(WorldEntityRenderEvent event, MatrixStack matrixStack, ItemStack stack, int light, float scale) {
      matrixStack.push();
      matrixStack.scale(scale, scale, scale);
      this.getItemRenderState(stack).render(matrixStack, event.getCommandQueue(), light, OverlayTexture.DEFAULT_UV, 0);
      matrixStack.pop();
   }

   private ItemRenderState getItemRenderState(ItemStack stack) {
      return this.itemRenderStateMap.computeIfAbsent(new ItemBo(stack), var1 -> {
         ItemRenderState var2 = new ItemRenderState();
         MeteorClient.mc.getItemModelManager().clearAndUpdate(var2, stack, ItemDisplayContext.FIXED, MeteorClient.mc.world, null, 0);
         return var2;
      });
   }

   private Direction findBestDirection(BlockPos blockPos, Vec3d cameraPos) {
      Vec3d var3 = new Vec3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
      List<Direction> var4 = Arrays.stream(Direction.values())
         .sorted((var3x, var4x) -> Double.compare(this.getDirectionScore(var3, cameraPos, var4x), this.getDirectionScore(var3, cameraPos, var3x)))
         .toList();

      for (Direction var6 : var4) {
         if (this.getDirectionScore(var3, cameraPos, var6) <= 0.0) {
            break;
         }

         if (!this.isDirectionBlocked(blockPos, var6)) {
            return var6;
         }
      }

      return (Direction)var4.getFirst();
   }

   private double getDirectionScore(Vec3d centerPos, Vec3d cameraPos, Direction direction) {
      Vec3d var4 = this.getFaceCenter(centerPos, direction);
      Vec3d var5 = cameraPos.subtract(var4);
      Vec3i var6 = direction.getVector();
      return var5.x * var6.getX() + var5.y * var6.getY() + var5.z * var6.getZ();
   }

   private Vec3d getFaceCenter(Vec3d pos, Direction direction) {
      return switch (direction) {
         case UP -> pos.add(0.0, 0.51, 0.0);
         case DOWN -> pos.add(0.0, -0.51, 0.0);
         case NORTH -> pos.add(0.0, 0.0, -0.51);
         case SOUTH -> pos.add(0.0, 0.0, 0.51);
         case WEST -> pos.add(-0.51, 0.0, 0.0);
         case EAST -> pos.add(0.51, 0.0, 0.0);
         default -> throw new MatchException(null, null);
      };
   }

   private boolean isDirectionBlocked(BlockPos blockPos, Direction direction) {
      BlockPos var3 = blockPos.offset(direction);
      BlockState var4 = MeteorClient.mc.world.getBlockState(var3);
      if (var4.isAir()) {
         return false;
      }

      if (var4.isOpaque() && var4.isFullCube(MeteorClient.mc.world, var3)) {
         return true;
      }

      BlockEntity var5 = MeteorClient.mc.world.getBlockEntity(var3);
      return var5 instanceof Inventory;
   }

   private Vec3d getFaceMarkPos(BlockPos blockPos, Direction direction) {
      double var3 = blockPos.getX() + 0.5;
      double var5 = blockPos.getY() + 0.5;
      double var7 = blockPos.getZ() + 0.5;
      switch (direction) {
         case UP:
            var5 += 0.51;
            break;
         case DOWN:
            var5 -= 0.51;
            break;
         case NORTH:
            var7 -= 0.51;
            break;
         case SOUTH:
            var7 += 0.51;
            break;
         case WEST:
            var3 -= 0.51;
            break;
         case EAST:
            var3 += 0.51;
      }

      return new Vec3d(var3, var5, var7);
   }

   public void hook() {
   }

   public void everything() {
      this.markMap.clear();
      this.doubleMarkMap.clear();
      this.itemRenderStateMap.clear();
      this.reset();
   }
}
