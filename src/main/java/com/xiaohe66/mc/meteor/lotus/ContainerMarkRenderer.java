package com.xiaohe66.mc.meteor.lotus;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen.CreativeScreenHandler;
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

public class ContainerMarkRenderer {
   private final Setting<Double> markerScale;
   private final Setting<Integer> markerDistance;
   private final Setting<Boolean> persistCache;
   private final Map<BlockPos, StorageWarp> storageWarpByBlockPos = new HashMap<>();
   private final Map<DoublePos, StorageWarp> storageWarpByDoublePos = new HashMap<>();
   private final Map<ItemBo, ItemRenderState> itemRenderStateByItemBo = new HashMap<>();
   private BlockPos blockPos;
   private BlockPos blockPos2;
   private long lastInteractionTick = -1L;
   private int lastScreenSyncId = -1;
   private int lastScreenRevision = -1;

   public ContainerMarkRenderer(Setting<Double> markerScale, Setting<Integer> markerDistance, Setting<Boolean> persistCache) {
      this.markerScale = markerScale;
      this.markerDistance = markerDistance;
      this.persistCache = persistCache;
   }

   public Map<BlockPos, StorageWarp> a() {
      return this.storageWarpByBlockPos;
   }

   public Map<DoublePos, StorageWarp> b() {
      return this.storageWarpByDoublePos;
   }

   public void c() {
      if ((Boolean)this.persistCache.get() && MeteorClient.mc.world != null) {
         if (!this.storageWarpByBlockPos.isEmpty() || !this.storageWarpByDoublePos.isEmpty()) {
            String text = LotusUtils.b();
            String text2 = LotusUtils.a();
            ContainerMarkStateManager.a(text, text2, this.storageWarpByBlockPos, this.storageWarpByDoublePos, MeteorClient.mc.world.getRegistryManager());
         }
      }
   }

   public void d() {
      if ((Boolean)this.persistCache.get()) {
         String text = LotusUtils.b();
         String text2 = LotusUtils.a();
         ContainerMarkStateManager.b(text, text2, this.storageWarpByBlockPos, this.storageWarpByDoublePos, MeteorClient.mc.world.getRegistryManager());
      }
   }

   public void e() {
      String text = LotusUtils.b();
      String text2 = LotusUtils.a();
      ContainerMarkStateManager.a(text, text2);
   }

   public void a(InteractBlockEvent event) {
      BlockPos blockPos3 = event.result.getBlockPos();
      if (HeBlockUtils.i(blockPos3)) {
         this.blockPos2 = blockPos3.toImmutable();
         this.lastInteractionTick = MeteorClient.mc.world == null ? -1L : MeteorClient.mc.world.getTime();
      } else {
         this.blockPos2 = null;
      }
   }

   public void a(OpenScreenEvent event) {
      if (event.screen instanceof HandledScreen handledScreen) {
         if (handledScreen.getScreenHandler() instanceof PlayerScreenHandler || handledScreen.getScreenHandler() instanceof CreativeScreenHandler) {
            this.j();
            return;
         }

         BlockPos blockPos3 = this.i();
         if (blockPos3 != null) {
            this.blockPos = blockPos3.toImmutable();
            this.lastScreenSyncId = -1;
         }
      }
   }

   private BlockPos i() {
      if (this.blockPos2 != null && MeteorClient.mc.world != null && MeteorClient.mc.world.getTime() - this.lastInteractionTick <= 5L && HeBlockUtils.i(this.blockPos2)) {
         return this.blockPos2;
      } else {
         if (MeteorClient.mc.crosshairTarget instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos3 = blockHitResult.getBlockPos();
            if (HeBlockUtils.i(blockPos3)) {
               return blockPos3;
            }
         }

         return null;
      }
   }

   public void f() {
      if (!(MeteorClient.mc.currentScreen instanceof HandledScreen)) {
         this.j();
      }
   }

   private void j() {
      this.blockPos = null;
      this.blockPos2 = null;
      this.lastScreenSyncId = -1;
      this.lastScreenRevision = -1;
   }

   public void a(ScreenHandler lastScreenSyncId) {
      if (this.blockPos != null) {
         if (lastScreenSyncId.syncId != this.lastScreenSyncId || lastScreenSyncId.getRevision() != this.lastScreenRevision) {
            this.lastScreenSyncId = lastScreenSyncId.syncId;
            this.lastScreenRevision = lastScreenSyncId.getRevision();
            int number = HeInvUtils.g();
            ItemStack[] stacks = new ItemStack[number];

            for (int slotIndex = 0; slotIndex < number; slotIndex++) {
               ItemStack stack = lastScreenSyncId.getSlot(slotIndex).getStack();
               stacks[slotIndex] = stack == null ? ItemStack.EMPTY : stack;
            }

            StorageWarp storageWarp = new StorageWarp(stacks);
            List items = PosUtils.a(this.blockPos);
            if (items.size() > 1) {
               DoublePos doublePos = new DoublePos((BlockPos)items.get(0), (BlockPos)items.get(1));
               this.storageWarpByDoublePos.put(doublePos, storageWarp);
            } else {
               this.storageWarpByBlockPos.put((BlockPos)items.getFirst(), storageWarp);
            }
         }
      }
   }

   public void a(WorldEntityRenderEvent event) {
      this.b(event);
      this.c(event);
   }

   private void b(WorldEntityRenderEvent event) {
      Vec3d position = event.c();
      this.storageWarpByBlockPos.entrySet().removeIf(value -> {
         BlockPos key = value.getKey();
         return !HeBlockUtils.i(key);
      });

      for (Entry entry : this.storageWarpByBlockPos.entrySet()) {
         BlockPos key2 = (BlockPos)entry.getKey();
         StorageWarp storageWarp = (StorageWarp)entry.getValue();
         Direction direction = this.a(key2, position);
         this.a(event, key2, direction, position, storageWarp);
      }
   }

   private void c(WorldEntityRenderEvent event) {
      Vec3d position = event.c();
      this.storageWarpByDoublePos.entrySet().removeIf(entry -> {
         DoublePos doublePos = entry.getKey();
         return !HeBlockUtils.i(doublePos.getFirst()) || !HeBlockUtils.i(doublePos.getSecond());
      });

      for (Entry entry2 : this.storageWarpByDoublePos.entrySet()) {
         DoublePos doublePos2 = (DoublePos)entry2.getKey();
         StorageWarp storageWarp = (StorageWarp)entry2.getValue();
         Direction direction = null;
         BlockPos blockPos3 = null;
         double decimalValue = -Double.MAX_VALUE;

         for (BlockPos blockPos4 : Arrays.asList(doublePos2.getFirst(), doublePos2.getSecond())) {
            Vec3d z = new Vec3d(blockPos4.getX() + 0.5, blockPos4.getY() + 0.5, blockPos4.getZ() + 0.5);

            for (Direction direction2 : Direction.values()) {
               double decimalValue2 = this.a(z, position, direction2);
               if (decimalValue2 > 0.0 && decimalValue2 > decimalValue && !this.a(blockPos4, direction2)) {
                  decimalValue = decimalValue2;
                  direction = direction2;
                  blockPos3 = blockPos4;
               }
            }
         }

         if (direction != null) {
            this.a(event, blockPos3, direction, position, storageWarp);
         }
      }
   }

   private void a(WorldEntityRenderEvent event, BlockPos blockPos3, Direction direction, Vec3d position, StorageWarp storageWarp) {
      Vec3d position2 = this.b(blockPos3, direction);
      double distance = position.distanceTo(position2);
      if (!(distance > ((Integer)this.markerDistance.get()).intValue())) {
         ItemBo itemBo = storageWarp.c();
         ItemStack stack = null;
         ItemStack stack2;
         if (itemBo == null) {
            stack2 = Items.BARRIER.getDefaultStack();
         } else if (HeItemUtils.a(itemBo.a())) {
            stack2 = itemBo.a().getDefaultStack();
            ItemStack stack3 = storageWarp.b();
            if (!stack3.isEmpty()) {
               stack = stack3;
            }
         } else {
            stack2 = storageWarp.b();
         }

         MatrixStack matrixStack = event.a();
         matrixStack.push();
         matrixStack.translate(position2.x - position.x, position2.y - position.y, position2.z - position.z);
         float floatValue;
         float floatValue2;
         if (direction.getAxis().isHorizontal()) {
            floatValue = 0.0F;
            floatValue2 = 180.0F - direction.getPositiveHorizontalDegrees();
         } else {
            floatValue = -90 * direction.getDirection().offset();
            floatValue2 = 180.0F;
         }

         matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(floatValue));
         matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(floatValue2));
         int number = WorldRenderer.getLightmapCoordinates(MeteorClient.mc.world, blockPos3.offset(direction));
         float floatValue3 = ((Double)this.markerScale.get()).floatValue();
         float floatValue4 = floatValue3 * 0.5F;
         if (stack != null) {
            float floatValue5 = floatValue3 * 0.8F;
            this.a(event, matrixStack, stack2, number, floatValue5);
            matrixStack.translate(0.0, 0.0, -0.25 * floatValue5);
            this.a(event, matrixStack, stack, number, floatValue4 * 0.6F);
         } else {
            this.a(event, matrixStack, stack2, number, floatValue4);
         }

         matrixStack.pop();
      }
   }

   private void a(WorldEntityRenderEvent event, MatrixStack matrixStack, ItemStack stack, int number, float floatValue) {
      matrixStack.push();
      matrixStack.scale(floatValue, floatValue, floatValue);
      this.a(stack).render(matrixStack, event.b(), number, OverlayTexture.DEFAULT_UV, 0);
      matrixStack.pop();
   }

   private ItemRenderState a(ItemStack stack) {
      return this.itemRenderStateByItemBo.computeIfAbsent(new ItemBo(stack), value -> {
         ItemRenderState itemRenderState = new ItemRenderState();
         MeteorClient.mc.getItemModelManager().clearAndUpdate(itemRenderState, stack, ItemDisplayContext.FIXED, MeteorClient.mc.world, null, 0);
         return itemRenderState;
      });
   }

   private Direction a(BlockPos blockPos3, Vec3d position) {
      Vec3d z = new Vec3d(blockPos3.getX() + 0.5, blockPos3.getY() + 0.5, blockPos3.getZ() + 0.5);
      List<Direction> directions = Arrays.stream(Direction.values()).sorted((value, value2) -> Double.compare(this.a(z, position, value2), this.a(z, position, value))).toList();

      for (Direction direction : directions) {
         if (this.a(z, position, direction) <= 0.0) {
            break;
         }

         if (!this.a(blockPos3, direction)) {
            return direction;
         }
      }

      return (Direction)directions.getFirst();
   }

   private double a(Vec3d position, Vec3d position2, Direction direction) {
      Vec3d position3 = this.a(position, direction);
      Vec3d position4 = position2.subtract(position3);
      Vec3i offset = direction.getVector();
      return position4.x * offset.getX() + position4.y * offset.getY() + position4.z * offset.getZ();
   }

   private Vec3d a(Vec3d position, Direction direction) {
      return switch (direction) {
         case UP -> position.add(0.0, 0.51, 0.0);
         case DOWN -> position.add(0.0, -0.51, 0.0);
         case NORTH -> position.add(0.0, 0.0, -0.51);
         case SOUTH -> position.add(0.0, 0.0, 0.51);
         case WEST -> position.add(-0.51, 0.0, 0.0);
         case EAST -> position.add(0.51, 0.0, 0.0);
         default -> throw new MatchException(null, null);
      };
   }

   private boolean a(BlockPos blockPos3, Direction direction) {
      BlockPos blockPos4 = blockPos3.offset(direction);
      BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos4);
      if (blockState.isAir()) {
         return false;
      } else if (blockState.isOpaque() && blockState.isFullCube(MeteorClient.mc.world, blockPos4)) {
         return true;
      } else {
         BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(blockPos4);
         return blockEntity instanceof Inventory;
      }
   }

   private Vec3d b(BlockPos blockPos3, Direction direction) {
      double x = blockPos3.getX() + 0.5;
      double y = blockPos3.getY() + 0.5;
      double z = blockPos3.getZ() + 0.5;
      switch (direction) {
         case UP:
            y += 0.51;
            break;
         case DOWN:
            y -= 0.51;
            break;
         case NORTH:
            z -= 0.51;
            break;
         case SOUTH:
            z += 0.51;
            break;
         case WEST:
            x -= 0.51;
            break;
         case EAST:
            x += 0.51;
      }

      return new Vec3d(x, y, z);
   }

   public void g() {
   }

   public void h() {
      this.storageWarpByBlockPos.clear();
      this.storageWarpByDoublePos.clear();
      this.itemRenderStateByItemBo.clear();
      this.j();
   }
}
