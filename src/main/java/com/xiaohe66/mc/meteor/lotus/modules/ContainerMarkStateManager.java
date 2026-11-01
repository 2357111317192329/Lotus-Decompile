package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Map.Entry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class ContainerMarkStateManager {
   private static final Logger log = LoggerFactory.getLogger(ContainerMarkStateManager.class);

   public ContainerMarkStateManager() {
   }

   public static void save(String var0, String var1, Map<BlockPos, StorageWarp> var2, Map<DoublePos, StorageWarp> var3, RegistryWrapper.WrapperLookup var4) {
      if (var0 != null && !var0.isBlank() && var1 != null && !var1.isBlank()) {
         try {
            RegistryOps var5 = RegistryOps.of(NbtOps.INSTANCE, var4);
            NbtCompound var6 = new NbtCompound();
            NbtList var7 = new NbtList();

            for (Entry var9 : var2.entrySet()) {
               NbtCompound var10 = writeStorageItem((StorageWarp)var9.getValue(), var5);
               var10.putInt("x", ((BlockPos)var9.getKey()).getX());
               var10.putInt("y", ((BlockPos)var9.getKey()).getY());
               var10.putInt("z", ((BlockPos)var9.getKey()).getZ());
               var7.add(var10);
            }

            var6.put("containers", var7);
            NbtList var15 = new NbtList();

            for (Entry var18 : var3.entrySet()) {
               NbtCompound var11 = writeStorageItem((StorageWarp)var18.getValue(), var5);
               BlockPos var12 = ((DoublePos)var18.getKey()).getPos1();
               BlockPos var13 = ((DoublePos)var18.getKey()).getPos2();
               var11.putInt("x1", var12.getX());
               var11.putInt("y1", var12.getY());
               var11.putInt("z1", var12.getZ());
               var11.putInt("x2", var13.getX());
               var11.putInt("y2", var13.getY());
               var11.putInt("z2", var13.getZ());
               var15.add(var11);
            }

            var6.put("doubleContainers", var15);
            Path var17 = cachePath(var0, var1);
            Files.createDirectories(var17.getParent());
            NbtIo.writeCompressed(var6, var17);
         } catch (IOException var14) {
            log.error("保存容器标识缓存失败", var14);
         }
      }
   }

   public static void load(String var0, String var1, Map<BlockPos, StorageWarp> var2, Map<DoublePos, StorageWarp> var3, RegistryWrapper.WrapperLookup var4) {
      if (var0 != null && !var0.isBlank() && var1 != null && !var1.isBlank()) {
         try {
            Path var5 = cachePath(var0, var1);
            if (!Files.exists(var5)) {
               return;
            }

            NbtCompound var6 = NbtIo.readCompressed(var5, NbtSizeTracker.ofUnlimitedBytes());
            RegistryOps var7 = RegistryOps.of(NbtOps.INSTANCE, var4);

            for (NbtElement var9 : var6.getListOrEmpty("containers")) {
               if (var9 instanceof NbtCompound var10) {
                  BlockPos var11 = new BlockPos(var10.getInt("x", 0), var10.getInt("y", 0), var10.getInt("z", 0));
                  StorageWarp var12 = readStorageItem(var10, var7, 27);
                  var2.put(var11, var12);
               }
            }

            for (NbtElement var16 : var6.getListOrEmpty("doubleContainers")) {
               if (var16 instanceof NbtCompound var17) {
                  BlockPos var18 = new BlockPos(var17.getInt("x1", 0), var17.getInt("y1", 0), var17.getInt("z1", 0));
                  BlockPos var19 = new BlockPos(var17.getInt("x2", 0), var17.getInt("y2", 0), var17.getInt("z2", 0));
                  StorageWarp var13 = readStorageItem(var17, var7, 54);
                  var3.put(new DoublePos(var18, var19), var13);
               }
            }
         } catch (IOException var14) {
            log.error("加载容器标识缓存失败", var14);
         }
      }
   }

   public static void delete(String var0, String var1) {
      if (var0 != null && !var0.isBlank() && var1 != null && !var1.isBlank()) {
         try {
            Files.deleteIfExists(cachePath(var0, var1));
         } catch (IOException var3) {
            log.error("删除容器标识缓存失败", var3);
         }
      }
   }

   private static NbtCompound writeStorageItem(StorageWarp var0, RegistryOps<NbtElement> var1) {
      NbtCompound var2 = new NbtCompound();
      int var3 = var0.getSize();
      NbtList var4 = new NbtList();

      for (int var5 = 0; var5 < var3; var5++) {
         ItemStack var6 = var0.getStack(var5);
         NbtCompound var7 = new NbtCompound();
         if (var6 != null && !var6.isEmpty()) {
            ItemStack.OPTIONAL_CODEC.encodeStart(var1, var6).result().ifPresent(var8 -> var7.put("stack", var8));
         }

         var4.add(var7);
      }

      var2.put("items", var4);
      return var2;
   }

   private static StorageWarp readStorageItem(NbtCompound var0, RegistryOps<NbtElement> var1, int var2) {
      ItemStack[] var3 = new ItemStack[var2];
      Arrays.fill(var3, ItemStack.EMPTY);
      NbtList var4 = var0.getListOrEmpty("items");
      int var5 = Math.min(var4.size(), var2);

      for (int var6 = 0; var6 < var5; var6++) {
         NbtElement var7 = (NbtElement)var4.get(var6);
         if (var7 instanceof NbtCompound var8) {
            var3[var6] = ItemStack.OPTIONAL_CODEC.parse(var1, var8.getCompoundOrEmpty("stack")).result().orElse(ItemStack.EMPTY);
         }
      }

      return new StorageWarp(var3);
   }

   private static Path cachePath(String var0, String var1) {
      return Const.LOTUS_DIR.resolve("preview").resolve(sanitize(var0)).resolve(sanitize(var1) + ".dat");
   }

   private static String sanitize(String var0) {
      return var0.replaceAll("[\\\\/:*?\"<>|]", "_");
   }
}
