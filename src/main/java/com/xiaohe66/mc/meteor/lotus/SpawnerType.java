package com.xiaohe66.mc.meteor.lotus;

import java.util.Set;
import net.minecraft.entity.EntityType;

public enum SpawnerType {
   a(
      "地牢",
      new OffsetRegion(-2, -1, -2, 1, 2, 1),
      EntityType.ZOMBIE,
      EntityType.ZOMBIE_VILLAGER,
      EntityType.ZOMBIFIED_PIGLIN,
      EntityType.ZOMBIE_HORSE,
      EntityType.ZOMBIE_NAUTILUS,
      EntityType.SKELETON,
      EntityType.WITHER_SKELETON,
      EntityType.SKELETON_HORSE,
      EntityType.SPIDER
   ),
   b("废弃矿井", new OffsetRegion(-1, 0, -1, 1, 1, 1), EntityType.CAVE_SPIDER),
   c("要塞", new OffsetRegion(-3, -2, -3, 3, 3, 3), EntityType.SILVERFISH),
   d("下界要塞", null, EntityType.BLAZE),
   e("堡垒遗迹", null, EntityType.MAGMA_CUBE),
   f("刷怪笼", null);

   private final String g;
   private final OffsetRegion offsetRegion;
   private final Set<EntityType<?>> entityTypeSet;

   private SpawnerType(String text, OffsetRegion offsetRegion, EntityType<?>... entityType) {
      this.g = text;
      this.offsetRegion = offsetRegion;
      this.entityTypeSet = Set.of(entityType);
   }

   public String a() {
      return this.g;
   }

   public OffsetRegion b() {
      return this.offsetRegion;
   }

   public Set<EntityType<?>> c() {
      return this.entityTypeSet;
   }

   // $VF: synthetic method
   private static SpawnerType[] d() {
      return new SpawnerType[]{a, b, c, d, e, f};
   }
}
