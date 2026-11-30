package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public class LogEvent extends Event {
   private String a;
   private RegistryKey<World> registryKey;
   private Vec3i offset;
   private String d;
   private String e;
   private transient String f;

   public LogEvent() {
      super(EventPhase.b);
   }

   public String a() {
      if (this.f == null) {
         this.f = this.a + "_" + this.registryKey.getValue().getPath() + "_" + this.d + "_";
      }

      return this.f;
   }

   public String b() {
      return this.a;
   }

   public void a(String text) {
      this.a = text;
   }

   public RegistryKey<World> c() {
      return this.registryKey;
   }

   public void a(RegistryKey<World> registryKey) {
      this.registryKey = registryKey;
   }

   public Vec3i d() {
      return this.offset;
   }

   public void a(Vec3i offset) {
      this.offset = offset;
   }

   public String k() {
      return this.d;
   }

   public void b(String text) {
      this.d = text;
   }

   public String l() {
      return this.e;
   }

   public void c(String text) {
      this.e = text;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (other != null && this.getClass() == other.getClass()) {
         LogEvent event = (LogEvent)other;
         if (!Objects.equals(this.a, event.a)) {
            return false;
         } else {
            return !Objects.equals(this.offset, event.offset) ? false : Objects.equals(this.e, event.e);
         }
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      int number = this.a != null ? this.a.hashCode() : 0;
      number = 31 * number + (this.offset != null ? this.offset.hashCode() : 0);
      return 31 * number + (this.e != null ? this.e.hashCode() : 0);
   }
}
