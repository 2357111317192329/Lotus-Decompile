package com.xiaohe66.mc.meteor.lotus.event;

import java.util.Objects;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class LogEvent extends Event {
    private String moduleName;
    private ResourceKey<Level> worldType;
    private Vec3i pos;
    private String key;
    private String msg;
    private transient String formatKey;

    public LogEvent() {
        super(Stage.Post);
    }

    public String formatKey() {
        if (this.formatKey == null) {
            this.formatKey = this.moduleName + "_" + this.worldType.identifier().getPath() + "_" + this.key + "_";
        }

        return this.formatKey;
    }

    public String getModuleName() {
        return this.moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public ResourceKey<Level> getWorldType() {
        return this.worldType;
    }

    public void setWorldType(ResourceKey<Level> worldType) {
        this.worldType = worldType;
    }

    public Vec3i getPos() {
        return this.pos;
    }

    public void setPos(Vec3i pos) {
        this.pos = pos;
    }

    public String getKey() {
        return this.key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getMsg() {
        return this.msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (other == null || this.getClass() != other.getClass()) {
            return false;
        }

        LogEvent event = (LogEvent) other;
        if (!Objects.equals(this.moduleName, event.moduleName)) {
            return false;
        }

        return Objects.equals(this.pos, event.pos) && Objects.equals(this.msg, event.msg);
    }

    @Override
    public int hashCode() {
        int number = this.moduleName != null ? this.moduleName.hashCode() : 0;
        number = 31 * number + (this.pos != null ? this.pos.hashCode() : 0);
        return 31 * number + (this.msg != null ? this.msg.hashCode() : 0);
    }
}
