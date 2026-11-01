package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dir;

public class ContainerHighlightRenderer {
   private final ContainerMarkRenderer markRenderer;
   private final Setting<Boolean> highlightChests;
   private final Setting<Boolean> highlightFrames;
   private final Setting<Integer> highlightDistance;
   private final Setting<SettingColor> highlightColor;
   private final Setting<Integer> markDistance;
   private final List<BlockPos> highlightBlockPosList = new ArrayList<>();
   private final List<DoublePos> highlightDoublePosList = new ArrayList<>();
   private final Set<ItemFrameEntity> highlightItemFrames = new HashSet<>();
   private int selectedSlot = -1;

   public ContainerHighlightRenderer(
      ContainerMarkRenderer markRenderer,
      Setting<Boolean> highlightChests,
      Setting<Boolean> highlightFrames,
      Setting<Integer> highlightDistance,
      Setting<SettingColor> highlightColor,
      Setting<Integer> markDistance
   ) {
      this.markRenderer = markRenderer;
      this.highlightChests = highlightChests;
      this.highlightFrames = highlightFrames;
      this.highlightDistance = highlightDistance;
      this.highlightColor = highlightColor;
      this.markDistance = markDistance;
   }

   public void render3D(Render3DEvent event) {
      int var2 = MeteorClient.mc.player.getInventory().getSelectedSlot();
      if (var2 != this.selectedSlot) {
         this.selectedSlot = var2;
         this.refresh();
      }

      Vec3d var3 = HePosUtils.getCameraPos();
      if (this.highlightChests.get()) {
         for (BlockPos var5 : this.highlightBlockPosList) {
            this.renderChestHighlight(event, var5, var3);
         }

         for (DoublePos var7 : this.highlightDoublePosList) {
            this.renderDoubleChestHighlight(event, var7, var3);
         }
      }

      if (this.highlightFrames.get()) {
         this.renderItemFrameHighlight(event, var3);
      }
   }

   private void refresh() {
      this.clear();
      ItemStack var1 = MeteorClient.mc.player.getInventory().getStack(this.selectedSlot);
      if (var1 != null && !var1.isEmpty()) {
         if (HeItemUtils.isShulkerBox(var1.getItem())) {
            ShulkerBoxReader var2 = new ShulkerBoxReader(var1);
            if (!var2.isEmpty()) {
               var1 = var2.getMaximumItem();
            }
         }

         ItemBo var9 = new ItemBo(var1);

         for (Entry var4 : this.markRenderer.getMarkMap().entrySet()) {
            StorageWarp var5 = (StorageWarp)var4.getValue();
            if (var5.contains(var9)) {
               this.highlightBlockPosList.add((BlockPos)var4.getKey());
            }
         }

         for (Entry var12 : this.markRenderer.getDoubleMarkMap().entrySet()) {
            StorageWarp var14 = (StorageWarp)var12.getValue();
            if (var14.contains(var9)) {
               this.highlightDoublePosList.add((DoublePos)var12.getKey());
            }
         }

         int var11 = this.markDistance.get();

         for (ItemFrameEntity var6 : MeteorClient.mc
            .world
            .getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(var11), var0 -> true)) {
            ItemStack var7 = var6.getHeldItemStack();
            if (var7 != null && !var7.isEmpty()) {
               if (HeItemUtils.isShulkerBox(var7.getItem())) {
                  ShulkerBoxReader var8 = new ShulkerBoxReader(var7);
                  if (!var8.isEmpty()) {
                     var7 = var8.getMaximumItem();
                  }
               }

               ItemBo var16 = new ItemBo(var7);
               if (var9.equals(var16)) {
                  this.highlightItemFrames.add(var6);
               }
            }
         }
      }
   }

   private void renderItemFrameHighlight(Render3DEvent render3DEvent, Vec3d cameraPos) {
      int var3 = this.highlightDistance.get();

      for (ItemFrameEntity var5 : this.highlightItemFrames) {
         if (var5.isAlive()) {
            BlockPos var6 = var5.getBlockPos();
            double var7 = cameraPos.distanceTo(var6.toCenterPos());
            if (!(var7 > var3)) {
               Box var9 = var5.getBoundingBox();
               render3DEvent.renderer
                  .box(
                     var9.minX,
                     var9.minY,
                     var9.minZ,
                     var9.maxX,
                     var9.maxY,
                     var9.maxZ,
                     this.highlightColor.get(),
                     this.highlightColor.get(),
                     ShapeMode.Both,
                     0
                  );
            }
         }
      }
   }

   private void renderChestHighlight(Render3DEvent render3DEvent, BlockPos blockPos, Vec3d cameraPos) {
      if (HeBlockUtils.hasBlockEntity(blockPos)) {
         double var4 = cameraPos.distanceTo(blockPos.toCenterPos());
         if (!(var4 > this.highlightDistance.get().intValue())) {
            double var6 = blockPos.getX();
            double var8 = blockPos.getY();
            double var10 = blockPos.getZ();
            double var12 = blockPos.getX() + 1;
            double var14 = blockPos.getY() + 1;
            double var16 = blockPos.getZ() + 1;
            BlockEntity var18 = MeteorClient.mc.world.getBlockEntity(blockPos);
            byte var19 = 0;
            if (var18 instanceof ChestBlockEntity) {
               double var20 = 0.0625;
               var6 += var20;
               var10 += var20;
               var12 -= var20;
               var14 -= var20 * 2.0;
               var16 -= var20;
            }

            render3DEvent.renderer.box(var6, var8, var10, var12, var14, var16, this.highlightColor.get(), this.highlightColor.get(), ShapeMode.Both, var19);
         }
      }
   }

   private void renderDoubleChestHighlight(Render3DEvent render3DEvent, DoublePos doublePos, Vec3d cameraPos) {
      BlockPos var4 = doublePos.getPos1();
      BlockPos var5 = doublePos.getPos2();
      if (HeBlockUtils.hasBlockEntity(var4) && HeBlockUtils.hasBlockEntity(var5)) {
         double var6 = (var4.getX() + var5.getX()) / 2.0 + 0.5;
         double var8 = (var4.getY() + var5.getY()) / 2.0 + 0.5;
         double var10 = (var4.getZ() + var5.getZ()) / 2.0 + 0.5;
         double var12 = cameraPos.distanceTo(new Vec3d(var6, var8, var10));
         if (!(var12 > this.highlightDistance.get().intValue())) {
            double var14 = Math.min(var4.getX(), var5.getX());
            double var16 = Math.min(var4.getY(), var5.getY());
            double var18 = Math.min(var4.getZ(), var5.getZ());
            double var20 = Math.max(var4.getX(), var5.getX()) + 1;
            double var22 = Math.max(var4.getY(), var5.getY()) + 1;
            double var24 = Math.max(var4.getZ(), var5.getZ()) + 1;
            BlockEntity var26 = MeteorClient.mc.world.getBlockEntity(var4);
            byte var27 = 0;
            if (var26 instanceof ChestBlockEntity) {
               double var28 = 0.0625;
               BlockState var30 = MeteorClient.mc.world.getBlockState(var4);
               if (var30.getBlock() instanceof ChestBlock && var30.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
                  Direction var31 = (Direction)var30.get(ChestBlock.FACING);
                  var27 = Dir.get(var31);
               }

               if (Dir.isNot(var27, (byte)32)) {
                  var14 += var28;
               }

               if (Dir.isNot(var27, (byte)8)) {
                  var18 += var28;
               }

               if (Dir.isNot(var27, (byte)64)) {
                  var20 -= var28;
               }

               var22 -= var28 * 2.0;
               if (Dir.isNot(var27, (byte)16)) {
                  var24 -= var28;
               }
            }

            render3DEvent.renderer.box(var14, var16, var18, var20, var22, var24, this.highlightColor.get(), this.highlightColor.get(), ShapeMode.Both, var27);
         }
      }
   }

   public void reset() {
      this.selectedSlot = -1;
      this.clear();
   }

   private void clear() {
      this.highlightBlockPosList.clear();
      this.highlightDoublePosList.clear();
      this.highlightItemFrames.clear();
   }
}
