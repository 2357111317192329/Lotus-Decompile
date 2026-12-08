package com.xiaohe66.mc.meteor.lotus.modules.spiral;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.xiaohe66.mc.meteor.lotus.util.Const;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MosquitoCoilStateManager {
    private static final Logger log = LoggerFactory.getLogger(MosquitoCoilStateManager.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void save(String serverId, String worldId, MosquitoCoilData data) {
        if (data == null || serverId == null || serverId.isBlank() || worldId == null || worldId.isBlank()) {
            return;
        }
        try {
            Path dir = getSaveDir(serverId);
            Files.createDirectories(dir);
            Path file = dir.resolve(sanitizeFileName(worldId) + ".json");
            Files.writeString(file, GSON.toJson(data));
        } catch (IOException e) {
            log.error("保存蚊香扫图状态失败", e);
        }
    }

    public static MosquitoCoilData load(String serverId, String worldId) {
        if (serverId == null || serverId.isBlank() || worldId == null || worldId.isBlank()) {
            return null;
        }
        try {
            Path file = getSaveDir(serverId).resolve(sanitizeFileName(worldId) + ".json");
            if (!Files.exists(file)) {
                return null;
            }
            String json = Files.readString(file);
            return GSON.fromJson(json, MosquitoCoilData.class);
        } catch (IOException e) {
            log.error("加载蚊香扫图状态失败", e);
            return null;
        }
    }

    public static void delete(String serverId, String worldId) {
        if (serverId == null || serverId.isBlank() || worldId == null || worldId.isBlank()) {
            return;
        }
        try {
            Path file = getSaveDir(serverId).resolve(sanitizeFileName(worldId) + ".json");
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.error("删除蚊香扫图状态失败", e);
        }
    }

    private static Path getSaveDir(String serverId) {
        String sanitized = sanitizeFileName(serverId);
        return Const.LOTUS_DIR.resolve("search").resolve(sanitized);
    }

    private static String sanitizeFileName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
