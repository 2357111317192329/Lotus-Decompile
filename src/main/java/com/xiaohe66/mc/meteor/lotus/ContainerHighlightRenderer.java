package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dir;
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

public class ContainerHighlightRenderer {
   private final ContainerMarkRenderer containerMarkRenderer;
   private final Setting<Boolean> b;
   private final Setting<Boolean> c;
   private final Setting<Integer> d;
   private final Setting<SettingColor> e;
   private final Setting<Integer> f;
   private final List<BlockPos> positions = new ArrayList<>();
   private final List<DoublePos> doublePosList = new ArrayList<>();
   private final Set<ItemFrameEntity> itemFrameEntitySet = new HashSet<>();
   private int j = -1;

   public ContainerHighlightRenderer(
      ContainerMarkRenderer containerMarkRenderer, Setting<Boolean> setting, Setting<Boolean> setting2, Setting<Integer> setting3, Setting<SettingColor> setting4, Setting<Integer> setting5
   ) {
      this.containerMarkRenderer = containerMarkRenderer;
      this.b = setting;
      this.c = setting2;
      this.d = setting3;
      this.e = setting4;
      this.f = setting5;
   }

   public void a(Render3DEvent event) {
      int selectedSlot = MeteorClient.mc.player.getInventory().getSelectedSlot();
      if (selectedSlot != this.j) {
         this.j = selectedSlot;
         this.b();
      }

      Vec3d position = HePosUtils.a();
      if ((Boolean)this.b.get()) {
         for (BlockPos blockPos : this.positions) {
            this.a(event, blockPos, position);
         }

         for (DoublePos doublePos : this.doublePosList) {
            this.a(event, doublePos, position);
         }
      }

      if ((Boolean)this.c.get()) {
         this.a(event, position);
      }
   }

   private void b() {
      this.c();
      ItemStack stack = MeteorClient.mc.player.getInventory().getStack(this.j);
      if (stack != null && !stack.isEmpty()) {
         if (HeItemUtils.a(stack.getItem())) {
            ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);
            if (!shulkerBoxReader.a()) {
               stack = shulkerBoxReader.g();
            }
         }

         ItemBo itemBo = new ItemBo(stack);

         for (Entry entry : this.containerMarkRenderer.a().entrySet()) {
            StorageWarp storageWarp = (StorageWarp)entry.getValue();
            if (storageWarp.a(itemBo)) {
               this.positions.add((BlockPos)entry.getKey());
            }
         }

         for (Entry entry2 : this.containerMarkRenderer.b().entrySet()) {
            StorageWarp storageWarp2 = (StorageWarp)entry2.getValue();
            if (storageWarp2.a(itemBo)) {
               this.doublePosList.add((DoublePos)entry2.getKey());
            }
         }

         int number = (Integer)this.f.get();

         for (ItemFrameEntity itemFrameEntity : MeteorClient.mc
            .world
            .getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(number), value -> true)) {
            ItemStack heldStack = itemFrameEntity.getHeldItemStack();
            if (heldStack != null && !heldStack.isEmpty()) {
               if (HeItemUtils.a(heldStack.getItem())) {
                  ShulkerBoxReader shulkerBoxReader2 = new ShulkerBoxReader(heldStack);
                  if (!shulkerBoxReader2.a()) {
                     heldStack = shulkerBoxReader2.g();
                  }
               }

               ItemBo itemBo2 = new ItemBo(heldStack);
               if (itemBo.equals(itemBo2)) {
                  this.itemFrameEntitySet.add(itemFrameEntity);
               }
            }
         }
      }
   }

   private void a(Render3DEvent event, Vec3d position) {
      int number = (Integer)this.d.get();

      for (ItemFrameEntity itemFrameEntity : this.itemFrameEntitySet) {
         if (itemFrameEntity.isAlive()) {
            BlockPos blockPos = itemFrameEntity.getBlockPos();
            double decimalValue = position.distanceTo(blockPos.toCenterPos());
            if (!(decimalValue > number)) {
               Box bounds = itemFrameEntity.getBoundingBox();
               event.renderer.box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, 0);
            }
         }
      }
   }

   private void a(Render3DEvent event, BlockPos blockPos, Vec3d position) {
      if (HeBlockUtils.i(blockPos)) {
         double decimalValue = position.distanceTo(blockPos.toCenterPos());
         if (!(decimalValue > ((Integer)this.d.get()).intValue())) {
            double x = blockPos.getX();
            double y = blockPos.getY();
            double z = blockPos.getZ();
            double x2 = blockPos.getX() + 1;
            double y2 = blockPos.getY() + 1;
            double z2 = blockPos.getZ() + 1;
            BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(blockPos);
            byte byteValue = 0;
            if (blockEntity instanceof ChestBlockEntity) {
               double decimalValue2 = 0.0625;
               x += decimalValue2;
               z += decimalValue2;
               x2 -= decimalValue2;
               y2 -= decimalValue2 * 2.0;
               z2 -= decimalValue2;
            }

            event.renderer.box(x, y, z, x2, y2, z2, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, byteValue);
         }
      }
   }

   private void a(Render3DEvent event, DoublePos doublePos, Vec3d position) {
      BlockPos blockPos = doublePos.getFirst();
      BlockPos blockPos2 = doublePos.getSecond();
      if (HeBlockUtils.i(blockPos) && HeBlockUtils.i(blockPos2)) {
         double x = (blockPos.getX() + blockPos2.getX()) / 2.0 + 0.5;
         double y = (blockPos.getY() + blockPos2.getY()) / 2.0 + 0.5;
         double z = (blockPos.getZ() + blockPos2.getZ()) / 2.0 + 0.5;
         double distance = position.distanceTo(new Vec3d(x, y, z));
         if (!(distance > ((Integer)this.d.get()).intValue())) {
            double total = Math.min(blockPos.getX(), blockPos2.getX());
            double decimalValue = Math.min(blockPos.getY(), blockPos2.getY());
            double total2 = Math.min(blockPos.getZ(), blockPos2.getZ());
            double total3 = Math.max(blockPos.getX(), blockPos2.getX()) + 1;
            double total4 = Math.max(blockPos.getY(), blockPos2.getY()) + 1;
            double total5 = Math.max(blockPos.getZ(), blockPos2.getZ()) + 1;
            BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(blockPos);
            byte byteValue = 0;
            if (blockEntity instanceof ChestBlockEntity) {
               double decimalValue2 = 0.0625;
               BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
               if (blockState.getBlock() instanceof ChestBlock && blockState.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
                  Direction direction = (Direction)blockState.get(ChestBlock.FACING);
                  byteValue = Dir.get(direction);
               }

               if (Dir.isNot(byteValue, (byte)32)) {
                  total += decimalValue2;
               }

               if (Dir.isNot(byteValue, (byte)8)) {
                  total2 += decimalValue2;
               }

               if (Dir.isNot(byteValue, (byte)64)) {
                  total3 -= decimalValue2;
               }

               total4 -= decimalValue2 * 2.0;
               if (Dir.isNot(byteValue, (byte)16)) {
                  total5 -= decimalValue2;
               }
            }

            event.renderer.box(total, decimalValue, total2, total3, total4, total5, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, byteValue);
         }
      }
   }

   public void a() {
      this.j = -1;
      this.c();
   }

   private void c() {
      this.positions.clear();
      this.doublePosList.clear();
      this.itemFrameEntitySet.clear();
   }
}
