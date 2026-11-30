package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class EntityList extends Module {
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   public final Setting<Set<EntityType<?>>> overworldEntities = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)new Builder().name("主世界实体")).description("仅在主世界显示的实体"))
            .defaultValue(new EntityType[]{EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.ZOMBIFIED_PIGLIN})
            .build()
      );
   public final Setting<Set<EntityType<?>>> netherEntities = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)new Builder().name("下界实体")).description("仅在下界显示的实体"))
            .defaultValue(
               new EntityType[]{
                  EntityType.PLAYER,
                  EntityType.EXPERIENCE_ORB,
                  EntityType.COW,
                  EntityType.SHEEP,
                  EntityType.PIG,
                  EntityType.HORSE,
                  EntityType.ZOMBIE,
                  EntityType.CREEPER,
                  EntityType.BOGGED,
                  EntityType.HUSK,
                  EntityType.SLIME,
                  EntityType.VILLAGER,
                  EntityType.SPIDER,
                  EntityType.CAVE_SPIDER,
                  EntityType.DROWNED,
                  EntityType.ZOMBIE_VILLAGER
               }
            )
            .build()
      );
   public final Setting<Set<EntityType<?>>> endEntities = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)new Builder().name("末地实体")).description("仅在末地显示的实体"))
            .defaultValue(new EntityType[]{EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.VILLAGER})
            .build()
      );
   public final Setting<SettingColor> entityColor = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("实体颜色"))
            .defaultValue(Color.MAGENTA)
            .build()
      );
   public final Setting<SettingColor> netheritePlayerColor = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("合金玩家颜色"))
            .defaultValue(Color.MAGENTA)
            .build()
      );
   public final Setting<SettingColor> diamondPlayerColor = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("钻石玩家颜色"))
            .defaultValue(new Color(0, 255, 255))
            .build()
      );
   public final Setting<SettingColor> otherPlayerColor = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("其他玩家颜色"))
            .defaultValue(Color.ORANGE)
            .build()
      );
   public final Setting<Integer> playerLimit = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("玩家数量限制"))
               .min(1)
               .sliderMax(64)
               .defaultValue(10))
            .build()
      );
   private final SettingGroup itemSettings = this.settings.createGroup("物品");
   public final Setting<List<Item>> priorityItems = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
                  .name("重点关注物品"))
               .defaultValue(
                  new Item[]{
                     Items.ELYTRA,
                     Items.SHULKER_BOX,
                     Items.WHITE_SHULKER_BOX,
                     Items.ORANGE_SHULKER_BOX,
                     Items.MAGENTA_SHULKER_BOX,
                     Items.LIGHT_BLUE_SHULKER_BOX,
                     Items.YELLOW_SHULKER_BOX,
                     Items.LIME_SHULKER_BOX,
                     Items.PINK_SHULKER_BOX,
                     Items.GRAY_SHULKER_BOX,
                     Items.LIGHT_GRAY_SHULKER_BOX,
                     Items.CYAN_SHULKER_BOX,
                     Items.PURPLE_SHULKER_BOX,
                     Items.BLUE_SHULKER_BOX,
                     Items.BROWN_SHULKER_BOX,
                     Items.GREEN_SHULKER_BOX,
                     Items.RED_SHULKER_BOX,
                     Items.BLACK_SHULKER_BOX,
                     Items.BUNDLE,
                     Items.WHITE_BUNDLE,
                     Items.ORANGE_BUNDLE,
                     Items.MAGENTA_BUNDLE,
                     Items.LIGHT_BLUE_BUNDLE,
                     Items.YELLOW_BUNDLE,
                     Items.LIME_BUNDLE,
                     Items.PINK_BUNDLE,
                     Items.GRAY_BUNDLE,
                     Items.LIGHT_GRAY_BUNDLE,
                     Items.CYAN_BUNDLE,
                     Items.PURPLE_BUNDLE,
                     Items.BLUE_BUNDLE,
                     Items.BROWN_BUNDLE,
                     Items.GREEN_BUNDLE,
                     Items.RED_BUNDLE,
                     Items.BLACK_BUNDLE,
                     Items.ANCIENT_DEBRIS,
                     Items.NETHERITE_SCRAP,
                     Items.NETHERITE_INGOT,
                     Items.NETHERITE_BLOCK,
                     Items.NETHERITE_SWORD,
                     Items.NETHERITE_AXE,
                     Items.NETHERITE_HOE,
                     Items.NETHERITE_PICKAXE,
                     Items.NETHERITE_SHOVEL,
                     Items.NETHERITE_HELMET,
                     Items.NETHERITE_CHESTPLATE,
                     Items.NETHERITE_LEGGINGS,
                     Items.NETHERITE_BOOTS,
                     Items.NETHERITE_SPEAR,
                     Items.END_CRYSTAL,
                     Items.ENCHANTED_GOLDEN_APPLE,
                     Items.MACE,
                     Items.HEAVY_CORE,
                     Items.CREEPER_HEAD,
                     Items.ZOMBIE_HEAD,
                     Items.SKELETON_SKULL,
                     Items.WITHER_SKELETON_SKULL,
                     Items.PLAYER_HEAD,
                     Items.PIGLIN_HEAD,
                     Items.DRAGON_HEAD
                  }
               )
               .onChanged(this::a))
            .build()
      );
   public final Setting<SettingColor> priorityItemColor = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("重点关注物品颜色"))
            .defaultValue(Color.RED)
            .build()
      );
   public final Setting<Boolean> notifyPriorityItems = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                  .name("重点关注物品通知"))
               .defaultValue(true))
            .build()
      );
   public final Setting<Integer> notificationScanInterval = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("通知检测时间"))
               .min(1)
               .sliderMax(5)
               .defaultValue(2))
            .build()
      );
   public final Setting<Integer> notificationCooldown = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("通知间隔时间"))
               .min(1)
               .sliderMax(10)
               .defaultValue(5))
            .build()
      );
   public final Setting<List<Item>> trackedItems = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
                  .name("关注物品"))
               .defaultValue(
                  new Item[]{
                     Items.DIAMOND_SWORD,
                     Items.DIAMOND_AXE,
                     Items.DIAMOND_HOE,
                     Items.DIAMOND_PICKAXE,
                     Items.DIAMOND_SHOVEL,
                     Items.DIAMOND_HELMET,
                     Items.DIAMOND_CHESTPLATE,
                     Items.DIAMOND_LEGGINGS,
                     Items.DIAMOND_BOOTS,
                     Items.COAL_ORE,
                     Items.DEEPSLATE_COAL_ORE,
                     Items.IRON_ORE,
                     Items.DEEPSLATE_IRON_ORE,
                     Items.COPPER_ORE,
                     Items.DEEPSLATE_COPPER_ORE,
                     Items.GOLD_ORE,
                     Items.DEEPSLATE_GOLD_ORE,
                     Items.REDSTONE_ORE,
                     Items.DEEPSLATE_REDSTONE_ORE,
                     Items.LAPIS_ORE,
                     Items.DEEPSLATE_LAPIS_ORE,
                     Items.DIAMOND_ORE,
                     Items.DEEPSLATE_DIAMOND_ORE,
                     Items.EMERALD_ORE,
                     Items.DEEPSLATE_EMERALD_ORE,
                     Items.NETHER_QUARTZ_ORE,
                     Items.NETHER_GOLD_ORE,
                     Items.RAW_IRON,
                     Items.RAW_COPPER,
                     Items.RAW_GOLD,
                     Items.COAL,
                     Items.IRON_INGOT,
                     Items.COPPER_INGOT,
                     Items.GOLD_INGOT,
                     Items.REDSTONE,
                     Items.LAPIS_LAZULI,
                     Items.DIAMOND,
                     Items.EMERALD,
                     Items.QUARTZ,
                     Items.AMETHYST_SHARD,
                     Items.COAL_BLOCK,
                     Items.IRON_BLOCK,
                     Items.COPPER_BLOCK,
                     Items.GOLD_BLOCK,
                     Items.REDSTONE_BLOCK,
                     Items.LAPIS_BLOCK,
                     Items.DIAMOND_BLOCK,
                     Items.EMERALD_BLOCK,
                     Items.QUARTZ_BLOCK,
                     Items.AMETHYST_BLOCK,
                     Items.SHULKER_SHELL,
                     Items.ENDER_PEARL,
                     Items.ENDER_CHEST,
                     Items.MUSIC_DISC_13,
                     Items.MUSIC_DISC_CAT,
                     Items.MUSIC_DISC_BLOCKS,
                     Items.MUSIC_DISC_CHIRP,
                     Items.MUSIC_DISC_FAR,
                     Items.MUSIC_DISC_MALL,
                     Items.MUSIC_DISC_MELLOHI,
                     Items.MUSIC_DISC_STAL,
                     Items.MUSIC_DISC_STRAD,
                     Items.MUSIC_DISC_WARD,
                     Items.MUSIC_DISC_11,
                     Items.MUSIC_DISC_WAIT,
                     Items.MUSIC_DISC_OTHERSIDE,
                     Items.MUSIC_DISC_5,
                     Items.MUSIC_DISC_PIGSTEP,
                     Items.MUSIC_DISC_RELIC,
                     Items.ENDER_EYE,
                     Items.END_ROD,
                     Items.SNIFFER_EGG,
                     Items.SEA_LANTERN,
                     Items.VERDANT_FROGLIGHT,
                     Items.OCHRE_FROGLIGHT,
                     Items.PEARLESCENT_FROGLIGHT,
                     Items.SHROOMLIGHT,
                     Items.BEACON,
                     Items.TNT,
                     Items.SLIME_BALL,
                     Items.SLIME_BLOCK,
                     Items.DRAGON_BREATH,
                     Items.GOLDEN_CARROT,
                     Items.GHAST_TEAR,
                     Items.BLAZE_ROD,
                     Items.BREEZE_ROD,
                     Items.NETHER_STAR,
                     Items.GOLDEN_APPLE,
                     Items.PORKCHOP,
                     Items.COOKED_PORKCHOP,
                     Items.BEEF,
                     Items.COOKED_BEEF,
                     Items.WIND_CHARGE,
                     Items.GOAT_HORN,
                     Items.RABBIT_FOOT,
                     Items.OMINOUS_TRIAL_KEY,
                     Items.TRIAL_KEY,
                     Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                     Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE,
                     Items.HONEY_BLOCK,
                     Items.TOTEM_OF_UNDYING,
                     Items.OMINOUS_BOTTLE,
                     Items.FIREWORK_ROCKET,
                     Items.PUMPKIN_PIE,
                     Items.CHORUS_FRUIT
                  }
               )
               .onChanged(this::b))
            .build()
      );
   public final Setting<SettingColor> trackedItemColor = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("关注物品颜色"))
            .defaultValue(Color.CYAN)
            .build()
      );
   public final Setting<SettingColor> otherItemColor = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("其他物品颜色"))
            .defaultValue(Color.YELLOW)
            .build()
      );
   public final Setting<Integer> otherItemLimit = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("其他物品数量限制"))
               .min(5)
               .sliderMax(30)
               .defaultValue(15))
            .build()
      );
   public final Setting<List<Item>> blacklistedItems = this.itemSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
                  .name("黑名单"))
               .onChanged(this::c))
            .build()
      );
   private final SettingGroup interfaceSettings = this.settings.createGroup("界面");
   private final SettingGroup renderSettings = this.settings.createGroup("渲染");
   public final Setting<Boolean> renderPriorityItems = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("重点关注物品渲染"))
                  .description("在世界中渲染重点关注物品的包围盒, 类似 ESP"))
               .defaultValue(true))
            .build()
      );
   public final Setting<ShapeMode> shapeMode = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("渲染模式"))
                     .description("包围盒的渲染方式"))
                  .defaultValue(ShapeMode.Both))
               .visible(this.renderPriorityItems::get))
            .build()
      );
   public final Setting<Double> fillOpacity = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("填充不透明度"))
                  .description("包围盒填充面的不透明度"))
               .defaultValue(0.3)
               .min(0.0)
               .sliderMax(1.0)
               .visible(this.renderPriorityItems::get))
            .build()
      );
   public final Setting<Boolean> drawConnectingLines = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("连接线"))
                     .description("从屏幕中心绘制一条到重点关注物品的连接线"))
                  .defaultValue(true))
               .visible(this.renderPriorityItems::get))
            .build()
      );
   public final Setting<Integer> offsetX = this.interfaceSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("X偏移"))
               .min(0)
               .sliderMax(2048)
               .defaultValue(20))
            .build()
      );
   public final Setting<Integer> offsetY = this.interfaceSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("Y偏移"))
               .min(0)
               .sliderMax(2048)
               .defaultValue(500))
            .build()
      );
   public final Setting<DisplaySide> displaySide = this.interfaceSettings
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("位置"))
                  .description("选择实体列表显示的位置"))
               .defaultValue(DisplaySide.a))
            .build()
      );
   public final Setting<Integer> rowHeight = this.interfaceSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("行高"))
               .min(0)
               .sliderMax(100)
               .defaultValue(20))
            .build()
      );
   public final Setting<Double> fontSize = this.interfaceSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder().name("字体大小"))
            .min(0.0)
            .sliderMax(6.0)
            .defaultValue(1.0)
            .build()
      );
   private final Set<Item> items = new HashSet<>((Collection<? extends Item>)this.priorityItems.get());
   private final Set<Item> items2 = new HashSet<>((Collection<? extends Item>)this.trackedItems.get());
   private final Set<Item> items3 = new HashSet<>((Collection<? extends Item>)this.blacklistedItems.get());
   private final List<PlayerWarp> playerWarpList = new ArrayList<>();
   private final List<PlayerWarp> playerWarpList2 = new ArrayList<>();
   private final Map<Item, ItemWarp> itemWarpByItem = new HashMap<>();
   private final Map<Item, ItemWarp> itemWarpByItem2 = new HashMap<>();
   private final Map<Item, ItemWarp> itemWarpByItem3 = new HashMap<>();
   private final Map<EntityType<?>, Integer> numberByEntityType = new HashMap<>();
   private final Color color = new Color();
   private final Color color2 = new Color();
   private boolean refreshPending;
   private long firstPriorityItemSeenMillis;
   private long lastNotificationMillis;

   public EntityList() {
      super(Const.category, "V实体列表", "显示实体列表, 可以按重要程度分组, 如红色为重点关注");
   }

   public void onActivate() {
      this.refreshPending = true;
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (!Utils.isLoading()) {
         if (this.isActive()) {
            if (this.refreshPending) {
               this.refreshPending = false;
               this.b();
               RegistryKey registryKey = this.mc.player.getEntityWorld().getRegistryKey();
               Set elements;
               if (registryKey == ServerWorld.NETHER) {
                  elements = (Set)this.netherEntities.get();
               } else if (registryKey == ServerWorld.OVERWORLD) {
                  elements = (Set)this.overworldEntities.get();
               } else {
                  elements = (Set)this.endEntities.get();
               }

               Vec3d position = HePosUtils.a();

               for (Entity entity : this.mc.world.getEntities()) {
                  if (entity instanceof ItemEntity itemEntity) {
                     this.a(entity, position, itemEntity);
                  } else {
                     this.a(entity, position, elements);
                  }
               }

               double decimalValue = ((Integer)this.offsetY.get()).intValue();
               int number = (Integer)this.playerLimit.get();
               decimalValue = this.a(this.playerWarpList, null, decimalValue, number);
               if (this.playerWarpList.size() < number) {
                  int size = number - this.playerWarpList.size();
                  decimalValue = this.a(this.playerWarpList2, ((SettingColor)Config.get().friendColor.get()).copy(), decimalValue, size);
               }

               decimalValue = this.a(this.itemWarpByItem, (Color)this.priorityItemColor.get(), decimalValue);
               decimalValue = this.a(this.itemWarpByItem2, (Color)this.trackedItemColor.get(), decimalValue);
               decimalValue = this.a(this.itemWarpByItem3, (Color)this.otherItemColor.get(), decimalValue);
               this.b(this.numberByEntityType, (Color)this.entityColor.get(), decimalValue);
               this.a();
               this.refreshPending = true;
            }
         }
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (!Utils.isLoading()) {
         if ((Boolean)this.renderPriorityItems.get()) {
            SettingColor color3 = (SettingColor)this.priorityItemColor.get();
            this.color.set(color3);
            this.color2.set(color3).a((int)(color3.a * (Double)this.fillOpacity.get()));

            for (Entity entity : this.mc.world.getEntities()) {
               if (entity instanceof ItemEntity itemEntity) {
                  Item item = itemEntity.getStack().getItem();
                  if (this.items.contains(item) && !this.items3.contains(item)) {
                     double decimalValue = MathHelper.lerp(event.tickDelta, entity.lastRenderX, entity.getX()) - entity.getX();
                     double decimalValue2 = MathHelper.lerp(event.tickDelta, entity.lastRenderY, entity.getY()) - entity.getY();
                     double decimalValue3 = MathHelper.lerp(event.tickDelta, entity.lastRenderZ, entity.getZ()) - entity.getZ();
                     Box bounds = entity.getBoundingBox();
                     event.renderer
                        .box(
                           decimalValue + bounds.minX,
                           decimalValue2 + bounds.minY,
                           decimalValue3 + bounds.minZ,
                           decimalValue + bounds.maxX,
                           decimalValue2 + bounds.maxY,
                           decimalValue3 + bounds.maxZ,
                           this.color2,
                           this.color,
                           (ShapeMode)this.shapeMode.get(),
                           0
                        );
                     if ((Boolean)this.drawConnectingLines.get() && !this.mc.options.hudHidden) {
                        double decimalValue4 = bounds.maxY - bounds.minY;
                        event.renderer
                           .line(
                              RenderUtils.center.x,
                              RenderUtils.center.y,
                              RenderUtils.center.z,
                              entity.getX() + decimalValue,
                              entity.getY() + decimalValue2 + decimalValue4 / 2.0,
                              entity.getZ() + decimalValue3,
                              this.color
                           );
                     }
                  }
               }
            }
         }
      }
   }

   private void a(Entity entity, Vec3d position, Set<EntityType<?>> entityTypeSet) {
      EntityType entityType = entity.getType();
      if (entityTypeSet.contains(entityType)) {
         if (entityType == EntityType.PLAYER) {
            if (entity != this.mc.player && this.playerWarpList.size() + this.playerWarpList.size() < (Integer)this.playerLimit.get()) {
               PlayerEntity playerEntity = (PlayerEntity)entity;
               String text = playerEntity.getName().getString();
               Item item = this.a(playerEntity);
               float floatValue = (float)position.distanceTo(entity.getEntityPos());
               PlayerWarp playerWarp = new PlayerWarp(text, item, floatValue);
               boolean condition = Friends.get().get(text) != null;
               if (condition) {
                  this.playerWarpList2.add(playerWarp);
               } else {
                  this.playerWarpList.add(playerWarp);
               }
            }
         } else if (this.numberByEntityType.containsKey(entityType) || this.numberByEntityType.size() < (Integer)this.otherItemLimit.get()) {
            Integer number = this.numberByEntityType.getOrDefault(entityType, 0);
            this.numberByEntityType.put(entityType, number + 1);
         }
      }
   }

   private void a(Entity entity, Vec3d position, ItemEntity itemEntity) {
      ItemStack stack = itemEntity.getStack();
      Item item = stack.getItem();
      if (!this.items3.contains(item)) {
         Map<Item, ItemWarp> itemWarpByItem4;
         if (this.items.contains(item)) {
            itemWarpByItem4 = this.itemWarpByItem;
         } else if (this.items2.contains(item)) {
            itemWarpByItem4 = this.itemWarpByItem2;
         } else {
            itemWarpByItem4 = this.itemWarpByItem3;
         }

         ItemWarp itemWarp = itemWarpByItem4.computeIfAbsent(item, value -> new ItemWarp());
         itemWarp.a(item);
         itemWarp.a(itemWarp.b() + stack.getCount());
         float floatValue = (float)position.distanceTo(entity.getEntityPos());
         if (floatValue < itemWarp.c()) {
            itemWarp.a(floatValue);
         }
      }
   }

   private void a() {
      if ((Boolean)this.notifyPriorityItems.get()) {
         long timestampMillis = System.currentTimeMillis();
         if (this.itemWarpByItem.isEmpty()) {
            this.firstPriorityItemSeenMillis = 0L;
         } else if (this.firstPriorityItemSeenMillis == 0L) {
            this.firstPriorityItemSeenMillis = timestampMillis;
         } else if (timestampMillis - this.firstPriorityItemSeenMillis > (Integer)this.notificationScanInterval.get() * 1000 && timestampMillis - this.lastNotificationMillis > (Integer)this.notificationCooldown.get() * 1000) {
            this.info("捡东西啦", new Object[0]);
            MeteorToast meteorToast = new meteordevelopment.meteorclient.utils.render.MeteorToast.Builder(this.title).icon(Items.CHEST).text("捡东西啦~").build();
            this.mc.getToastManager().add(meteorToast);
            this.lastNotificationMillis = timestampMillis;
         }
      }
   }

   private double a(List<PlayerWarp> playerWarpList3, Color color3, double total, int number) {
      if (playerWarpList3.isEmpty()) {
         return total;
      } else {
         playerWarpList3.sort((playerWarp, playerWarp2) -> Float.compare(playerWarp.c(), playerWarp2.c()));
         int number2 = Math.min(playerWarpList3.size(), number);

         for (int index = 0; index < number2; index++) {
            PlayerWarp playerWarp3 = (PlayerWarp)playerWarpList3.get(index);
            Item item = playerWarp3.b();
            String text;
            Color color4;
            if (item == Items.NETHERITE_BLOCK) {
               text = "合金甲";
               color4 = (Color)this.netheritePlayerColor.get();
            } else if (item == Items.DIAMOND_BLOCK) {
               text = "钻石甲";
               color4 = (Color)this.diamondPlayerColor.get();
            } else if (item == Items.AIR) {
               text = "裸奔";
               color4 = Color.WHITE;
            } else {
               text = "着甲";
               color4 = (Color)this.otherPlayerColor.get();
            }

            String text2 = String.format("[%s] %s %.1fm", text, playerWarp3.a(), playerWarp3.c());
            Color color5 = color3 != null ? color3 : color4;
            this.a(text2, color5, total);
            total += ((Integer)this.rowHeight.get()).intValue() * this.fontSize.get();
         }

         return total;
      }
   }

   private double a(Map<Item, ItemWarp> itemWarpByItem4, Color color3, double total) {
      if (itemWarpByItem4.isEmpty()) {
         return total;
      } else {
         for (ItemWarp itemWarp : itemWarpByItem4.values()) {
            String text = Names.get(itemWarp.a());
            String text2 = String.format("%s x%s  (%.1f m)", text, itemWarp.b(), itemWarp.c());
            this.a(text2, color3, total);
            total += ((Integer)this.rowHeight.get()).intValue() * this.fontSize.get();
         }

         return total;
      }
   }

   private double b(Map<EntityType<?>, Integer> numberByEntityType2, Color color3, double total) {
      if (numberByEntityType2.isEmpty()) {
         return total;
      } else {
         for (Entry entry : numberByEntityType2.entrySet()) {
            String text = Names.get((EntityType)entry.getKey());
            String text2 = String.format("%s x%s", text, entry.getValue());
            this.a(text2, color3, total);
            total += ((Integer)this.rowHeight.get()).intValue() * this.fontSize.get();
         }

         return total;
      }
   }

   private void a(String text, Color color3, double decimalValue) {
      TextRenderer textRenderer = TextRenderer.get();
      textRenderer.begin((Double)this.fontSize.get());
      int number;
      if (this.displaySide.get() == DisplaySide.b) {
         int width = (int)textRenderer.getWidth(text);
         number = this.mc.getWindow().getWidth() - width - (Integer)this.offsetX.get();
      } else {
         number = (Integer)this.offsetX.get();
      }

      textRenderer.render(text, number, decimalValue, color3, false);
      textRenderer.end();
   }

   private Item a(PlayerEntity playerEntity) {
      Item item = playerEntity.getEquippedStack(EquipmentSlot.HEAD).getItem();
      Item item2 = playerEntity.getEquippedStack(EquipmentSlot.CHEST).getItem();
      Item item3 = playerEntity.getEquippedStack(EquipmentSlot.LEGS).getItem();
      Item item4 = playerEntity.getEquippedStack(EquipmentSlot.FEET).getItem();
      if (HeItemUtils.a(item, item2, item3, item4)) {
         return Items.AIR;
      } else if (HeItemUtils.d(item) || HeItemUtils.d(item2) || HeItemUtils.d(item3) || HeItemUtils.d(item4)) {
         return Items.NETHERITE_BLOCK;
      } else {
         return !HeItemUtils.e(item) && !HeItemUtils.e(item2) && !HeItemUtils.e(item3) && !HeItemUtils.e(item4) ? Items.DIAMOND : Items.DIAMOND_BLOCK;
      }
   }

   private void b() {
      this.playerWarpList.clear();
      this.playerWarpList2.clear();
      this.itemWarpByItem.clear();
      this.itemWarpByItem2.clear();
      this.itemWarpByItem3.clear();
      this.numberByEntityType.clear();
   }

   private void a(List<Item> items4) {
      this.items.clear();
      this.items.addAll(items4);
   }

   private void b(List<Item> items4) {
      this.items2.clear();
      this.items2.addAll((Collection<? extends Item>)this.trackedItems.get());
   }

   private void c(List<Item> items4) {
      this.items3.clear();
      this.items3.addAll((Collection<? extends Item>)this.blacklistedItems.get());
   }
}
