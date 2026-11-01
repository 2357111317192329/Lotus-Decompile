package com.xiaohe66.mc.meteor.lotus.bo;

import net.minecraft.entity.EntityType;
import java.util.Set;

public enum SpawnerType {
   DUNGEON(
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
   MINESHAFT("废弃矿井", new OffsetRegion(-1, 0, -1, 1, 1, 1), EntityType.CAVE_SPIDER),
   STRONGHOLD("要塞", new OffsetRegion(-3, -2, -3, 3, 3, 3), EntityType.SILVERFISH),
   FORTRESS("下界要塞", null, EntityType.BLAZE),
   BASTION("堡垒遗迹", null, EntityType.MAGMA_CUBE),
   UNKNOWN("刷怪笼", null);

   private final String displayName;
   private final OffsetRegion region;
   private final Set<EntityType<?>> entityTypes;

   SpawnerType(String var3, OffsetRegion var4, EntityType<?>... var5) {
      this.displayName = var3;
      this.region = var4;
      this.entityTypes = Set.of(var5);
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public OffsetRegion getRegion() {
      return this.region;
   }

   public Set<EntityType<?>> getEntityTypes() {
      return this.entityTypes;
   }
}
