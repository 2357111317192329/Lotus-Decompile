package com.xiaohe66.mc.meteor.lotus.event;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import java.util.Objects;

public class LogEvent extends Event {
   private String moduleName;
   private RegistryKey<World> worldType;
   private Vec3i pos;
   private String key;
   private String msg;
   private transient String formatKey;

   public LogEvent() {
      super(Event.Stage.Post);
   }

   public String formatKey() {
      if (this.formatKey == null) {
         this.formatKey = this.moduleName + "_" + this.worldType.getValue().getPath() + "_" + this.key + "_";
      }

      return this.formatKey;
   }

   public String getModuleName() {
      return this.moduleName;
   }

   public void setModuleName(String moduleName) {
      this.moduleName = moduleName;
   }

   public RegistryKey<World> getWorldType() {
      return this.worldType;
   }

   public void setWorldType(RegistryKey<World> worldType) {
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
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      }

      if (o != null && this.getClass() == o.getClass()) {
         LogEvent var2 = (LogEvent)o;
         if (!Objects.equals(this.moduleName, var2.moduleName)) {
            return false;
         } else {
            return !Objects.equals(this.pos, var2.pos) ? false : Objects.equals(this.msg, var2.msg);
         }
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int var1 = this.moduleName != null ? this.moduleName.hashCode() : 0;
      var1 = 31 * var1 + (this.pos != null ? this.pos.hashCode() : 0);
      return 31 * var1 + (this.msg != null ? this.msg.hashCode() : 0);
   }
}
