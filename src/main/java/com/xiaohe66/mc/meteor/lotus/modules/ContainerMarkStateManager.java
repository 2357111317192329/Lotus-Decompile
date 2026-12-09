package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ContainerMarkStateManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ContainerMarkStateManager.class);

    public static void save(String serverId, String worldId, Map<BlockPos, StorageWarp> markMap, Map<DoublePos, StorageWarp> doubleMarkMap, HolderLookup.Provider lookup) {
        if (serverId != null && !serverId.isBlank() && worldId != null && !worldId.isBlank()) {
            try {
                RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, lookup);
                CompoundTag root = new CompoundTag();
                ListTag containers = new ListTag();

                for (Map.Entry<BlockPos, StorageWarp> entry : markMap.entrySet()) {
                    CompoundTag tag = writeStorageItem(entry.getValue(), ops);
                    tag.putInt("x", entry.getKey().getX());
                    tag.putInt("y", entry.getKey().getY());
                    tag.putInt("z", entry.getKey().getZ());
                    containers.add(tag);
                }

                root.put("containers", containers);
                ListTag doubleContainers = new ListTag();

                for (Map.Entry<DoublePos, StorageWarp> entry : doubleMarkMap.entrySet()) {
                    CompoundTag tag = writeStorageItem(entry.getValue(), ops);
                    BlockPos pos1 = entry.getKey().getPos1();
                    BlockPos pos2 = entry.getKey().getPos2();
                    tag.putInt("x1", pos1.getX());
                    tag.putInt("y1", pos1.getY());
                    tag.putInt("z1", pos1.getZ());
                    tag.putInt("x2", pos2.getX());
                    tag.putInt("y2", pos2.getY());
                    tag.putInt("z2", pos2.getZ());
                    doubleContainers.add(tag);
                }

                root.put("doubleContainers", doubleContainers);
                Path path = cachePath(serverId, worldId);
                Files.createDirectories(path.getParent());
                NbtIo.writeCompressed(root, path);
            } catch (IOException exception) {
                LOGGER.error("保存容器标识缓存失败", exception);
            }
        }
    }

    public static void load(String serverId, String worldId, Map<BlockPos, StorageWarp> markMap, Map<DoublePos, StorageWarp> doubleMarkMap, HolderLookup.Provider lookup) {
        if (serverId != null && !serverId.isBlank() && worldId != null && !worldId.isBlank()) {
            try {
                Path path = cachePath(serverId, worldId);
                if (!Files.exists(path)) {
                    return;
                }

                CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
                RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, lookup);

                for (Tag element : root.getListOrEmpty("containers")) {
                    if (element instanceof CompoundTag tag) {
                        BlockPos pos = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
                        StorageWarp storageWarp = readStorageItem(tag, ops, 27);
                        markMap.put(pos, storageWarp);
                    }
                }

                for (Tag element : root.getListOrEmpty("doubleContainers")) {
                    if (element instanceof CompoundTag tag) {
                        BlockPos pos1 = new BlockPos(tag.getIntOr("x1", 0), tag.getIntOr("y1", 0), tag.getIntOr("z1", 0));
                        BlockPos pos2 = new BlockPos(tag.getIntOr("x2", 0), tag.getIntOr("y2", 0), tag.getIntOr("z2", 0));
                        StorageWarp storageWarp = readStorageItem(tag, ops, 54);
                        doubleMarkMap.put(new DoublePos(pos1, pos2), storageWarp);
                    }
                }
            } catch (IOException exception) {
                LOGGER.error("加载容器标识缓存失败", exception);
            }
        }
    }

    public static void delete(String serverId, String worldId) {
        if (serverId != null && !serverId.isBlank() && worldId != null && !worldId.isBlank()) {
            try {
                Files.deleteIfExists(cachePath(serverId, worldId));
            } catch (IOException exception) {
                LOGGER.error("删除容器标识缓存失败", exception);
            }
        }
    }

    private static CompoundTag writeStorageItem(StorageWarp storageWarp, RegistryOps<Tag> ops) {
        CompoundTag tag = new CompoundTag();
        int size = storageWarp.getSize();
        ListTag items = new ListTag();

        for (int index = 0; index < size; index++) {
            ItemStack stack = storageWarp.getStack(index);
            CompoundTag itemTag = new CompoundTag();
            if (stack != null && !stack.isEmpty()) {
                ItemStack.OPTIONAL_CODEC.encodeStart(ops, stack).result().ifPresent(value -> itemTag.put("stack", value));
            }

            items.add(itemTag);
        }

        tag.put("items", items);
        return tag;
    }

    private static StorageWarp readStorageItem(CompoundTag tag, RegistryOps<Tag> ops, int size) {
        ItemStack[] stacks = new ItemStack[size];
        Arrays.fill(stacks, ItemStack.EMPTY);
        ListTag items = tag.getListOrEmpty("items");
        int count = Math.min(items.size(), size);

        for (int index = 0; index < count; index++) {
            Tag element = items.get(index);
            if (element instanceof CompoundTag itemTag) {
                stacks[index] = ItemStack.OPTIONAL_CODEC.parse(ops, itemTag.getCompoundOrEmpty("stack")).result().orElse(ItemStack.EMPTY);
            }
        }

        return new StorageWarp(stacks);
    }

    private static Path cachePath(String serverId, String worldId) {
        return Const.LOTUS_DIR.resolve("preview").resolve(sanitize(serverId)).resolve(sanitize(worldId) + ".dat");
    }

    private static String sanitize(String value) {
        return value.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
