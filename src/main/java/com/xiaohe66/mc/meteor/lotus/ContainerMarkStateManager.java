package com.xiaohe66.mc.meteor.lotus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ContainerMarkStateManager {
   private static final Logger LOGGER = LoggerFactory.getLogger(ContainerMarkStateManager.class);

   public static void a(String text, String text2, Map<BlockPos, StorageWarp> storageWarpByBlockPos, Map<DoublePos, StorageWarp> storageWarpByDoublePos, WrapperLookup wrapperLookup) {
      if (text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            RegistryOps registryOps = RegistryOps.of(NbtOps.INSTANCE, wrapperLookup);
            NbtCompound nbtCompound = new NbtCompound();
            NbtList nbtList = new NbtList();

            for (Entry entry : storageWarpByBlockPos.entrySet()) {
               NbtCompound nbtCompound2 = a((StorageWarp)entry.getValue(), registryOps);
               nbtCompound2.putInt("x", ((BlockPos)entry.getKey()).getX());
               nbtCompound2.putInt("y", ((BlockPos)entry.getKey()).getY());
               nbtCompound2.putInt("z", ((BlockPos)entry.getKey()).getZ());
               nbtList.add(nbtCompound2);
            }

            nbtCompound.put("containers", nbtList);
            NbtList nbtList2 = new NbtList();

            for (Entry entry2 : storageWarpByDoublePos.entrySet()) {
               NbtCompound nbtCompound3 = a((StorageWarp)entry2.getValue(), registryOps);
               BlockPos blockPos = ((DoublePos)entry2.getKey()).getFirst();
               BlockPos blockPos2 = ((DoublePos)entry2.getKey()).getSecond();
               nbtCompound3.putInt("x1", blockPos.getX());
               nbtCompound3.putInt("y1", blockPos.getY());
               nbtCompound3.putInt("z1", blockPos.getZ());
               nbtCompound3.putInt("x2", blockPos2.getX());
               nbtCompound3.putInt("y2", blockPos2.getY());
               nbtCompound3.putInt("z2", blockPos2.getZ());
               nbtList2.add(nbtCompound3);
            }

            nbtCompound.put("doubleContainers", nbtList2);
            Path path = b(text, text2);
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(nbtCompound, path);
         } catch (IOException ioException) {
            LOGGER.error("保存容器标识缓存失败", ioException);
         }
      }
   }

   public static void b(String text, String text2, Map<BlockPos, StorageWarp> storageWarpByBlockPos, Map<DoublePos, StorageWarp> storageWarpByDoublePos, WrapperLookup wrapperLookup) {
      if (text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            Path path = b(text, text2);
            if (!Files.exists(path)) {
               return;
            }

            NbtCompound nbtCompound = NbtIo.readCompressed(path, NbtSizeTracker.ofUnlimitedBytes());
            RegistryOps registryOps = RegistryOps.of(NbtOps.INSTANCE, wrapperLookup);

            for (NbtElement nbtElement : nbtCompound.getListOrEmpty("containers")) {
               if (nbtElement instanceof NbtCompound nbtCompound2) {
                  BlockPos blockPos = new BlockPos(nbtCompound2.getInt("x", 0), nbtCompound2.getInt("y", 0), nbtCompound2.getInt("z", 0));
                  StorageWarp storageWarp = a(nbtCompound2, registryOps, 27);
                  storageWarpByBlockPos.put(blockPos, storageWarp);
               }
            }

            for (NbtElement nbtElement2 : nbtCompound.getListOrEmpty("doubleContainers")) {
               if (nbtElement2 instanceof NbtCompound nbtCompound3) {
                  BlockPos blockPos2 = new BlockPos(nbtCompound3.getInt("x1", 0), nbtCompound3.getInt("y1", 0), nbtCompound3.getInt("z1", 0));
                  BlockPos blockPos3 = new BlockPos(nbtCompound3.getInt("x2", 0), nbtCompound3.getInt("y2", 0), nbtCompound3.getInt("z2", 0));
                  StorageWarp storageWarp2 = a(nbtCompound3, registryOps, 54);
                  storageWarpByDoublePos.put(new DoublePos(blockPos2, blockPos3), storageWarp2);
               }
            }
         } catch (IOException ioException) {
            LOGGER.error("加载容器标识缓存失败", ioException);
         }
      }
   }

   public static void a(String text, String text2) {
      if (text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            Files.deleteIfExists(b(text, text2));
         } catch (IOException ioException) {
            LOGGER.error("删除容器标识缓存失败", ioException);
         }
      }
   }

   private static NbtCompound a(StorageWarp storageWarp, RegistryOps<NbtElement> registryOps) {
      NbtCompound nbtCompound = new NbtCompound();
      int number = storageWarp.a();
      NbtList nbtList = new NbtList();

      for (int index = 0; index < number; index++) {
         ItemStack stack = storageWarp.a(index);
         NbtCompound nbtCompound2 = new NbtCompound();
         if (stack != null && !stack.isEmpty()) {
            ItemStack.OPTIONAL_CODEC.encodeStart(registryOps, stack).result().ifPresent(value -> nbtCompound2.put("stack", value));
         }

         nbtList.add(nbtCompound2);
      }

      nbtCompound.put("items", nbtList);
      return nbtCompound;
   }

   private static StorageWarp a(NbtCompound nbtCompound, RegistryOps<NbtElement> registryOps, int number) {
      ItemStack[] stacks = new ItemStack[number];
      Arrays.fill(stacks, ItemStack.EMPTY);
      NbtList nbtList = nbtCompound.getListOrEmpty("items");
      int number2 = Math.min(nbtList.size(), number);

      for (int index = 0; index < number2; index++) {
         NbtElement nbtElement = (NbtElement)nbtList.get(index);
         if (nbtElement instanceof NbtCompound nbtCompound2) {
            stacks[index] = ItemStack.OPTIONAL_CODEC.parse(registryOps, nbtCompound2.getCompoundOrEmpty("stack")).result().orElse(ItemStack.EMPTY);
         }
      }

      return new StorageWarp(stacks);
   }

   private static Path b(String text, String text2) {
      return Const.path.resolve("preview").resolve(a(text)).resolve(a(text2) + ".dat");
   }

   private static String a(String text) {
      return text.replaceAll("[\\\\/:*?\"<>|]", "_");
   }
}
