package com.xiaohe66.mc.meteor.lotus.modules;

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
import com.xiaohe66.mc.meteor.lotus.bo.ItemWarp;
import com.xiaohe66.mc.meteor.lotus.bo.PlayerWarp;
import com.xiaohe66.mc.meteor.lotus.modules.entitylist.DisplaySide;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import java.util.ArrayList;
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

public class EntityList extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<Set<EntityType<?>>> entitys = this.sgGeneral
      .add(new Builder().name("主世界实体").description("仅在主世界显示的实体").defaultValue(EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.ZOMBIFIED_PIGLIN).build());
   public final Setting<Set<EntityType<?>>> netherEntitys = this.sgGeneral
      .add(
         new Builder()
            .name("下界实体")
            .description("仅在下界显示的实体")
            .defaultValue(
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
            )
            .build()
      );
   public final Setting<Set<EntityType<?>>> endEntitys = this.sgGeneral
      .add(new Builder().name("末地实体").description("仅在末地显示的实体").defaultValue(EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.VILLAGER).build());
   public final Setting<SettingColor> entitysColor = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("实体颜色").defaultValue(Color.MAGENTA).build());
   public final Setting<SettingColor> netheritePlayerColor = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("合金玩家颜色").defaultValue(Color.MAGENTA).build());
   public final Setting<SettingColor> diamondPlayerColor = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("钻石玩家颜色").defaultValue(new Color(0, 255, 255)).build());
   public final Setting<SettingColor> otherPlayerColor = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("其他玩家颜色").defaultValue(Color.ORANGE).build());
   public final Setting<Integer> playerLimit = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("玩家数量限制").min(1).sliderMax(64).defaultValue(10).build());
   private final SettingGroup itemGroup = this.settings.createGroup("物品");
   public final Setting<List<Item>> items1 = this.itemGroup
      .add(
         new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
            .name("重点关注物品")
            .defaultValue(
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
            )
            .onChanged(this::setItems1)
            .build()
      );
   public final Setting<SettingColor> items1Color = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("重点关注物品颜色").defaultValue(Color.RED).build());
   public final Setting<Boolean> sendNotifications = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("重点关注物品通知").defaultValue(true).build());
   public final Setting<Integer> sendNotificationsCheckSeconds = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("通知检测时间").min(1).sliderMax(5).defaultValue(2).build());
   public final Setting<Integer> sendNotificationsIntervalSeconds = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("通知间隔时间").min(1).sliderMax(10).defaultValue(5).build());
   public final Setting<List<Item>> items2 = this.itemGroup
      .add(
         new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
            .name("关注物品")
            .defaultValue(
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
            )
            .onChanged(this::setItems2)
            .build()
      );
   public final Setting<SettingColor> items2Color = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("关注物品颜色").defaultValue(Color.CYAN).build());
   public final Setting<SettingColor> itemsColor = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("其他物品颜色").defaultValue(Color.YELLOW).build());
   public final Setting<Integer> otherItemsLimit = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("其他物品数量限制").min(5).sliderMax(30).defaultValue(15).build());
   public final Setting<List<Item>> blackList = this.itemGroup
      .add(new meteordevelopment.meteorclient.settings.ItemListSetting.Builder().name("黑名单").onChanged(this::setBlackList).build());
   private final SettingGroup ui = this.settings.createGroup("界面");
   private final SettingGroup renderGroup = this.settings.createGroup("渲染");
   public final Setting<Boolean> renderImportantItems = this.renderGroup
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("重点关注物品渲染").description("在世界中渲染重点关注物品的包围盒, 类似 ESP").defaultValue(true).build()
      );
   public final Setting<ShapeMode> renderMode = this.renderGroup
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("渲染模式"))
                     .description("包围盒的渲染方式"))
                  .defaultValue(ShapeMode.Both))
               .visible(this.renderImportantItems::get))
            .build()
      );
   public final Setting<Double> fillOpacity = this.renderGroup
      .add(
         new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
            .name("填充不透明度")
            .description("包围盒填充面的不透明度")
            .defaultValue(0.3)
            .min(0.0)
            .sliderMax(1.0)
            .visible(this.renderImportantItems::get)
            .build()
      );
   public final Setting<Boolean> connectionLine = this.renderGroup
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("连接线")
            .description("从屏幕中心绘制一条到重点关注物品的连接线")
            .defaultValue(true)
            .visible(this.renderImportantItems::get)
            .build()
      );
   public final Setting<Integer> xOffset = this.ui
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("X偏移").min(0).sliderMax(2048).defaultValue(20).build());
   public final Setting<Integer> yOffset = this.ui
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("Y偏移").min(0).sliderMax(2048).defaultValue(500).build());
   public final Setting<DisplaySide> displaySide = this.ui
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("位置"))
                  .description("选择实体列表显示的位置"))
               .defaultValue(DisplaySide.Left))
            .build()
      );
   public final Setting<Integer> lineHeight = this.ui
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("行高").min(0).sliderMax(100).defaultValue(20).build());
   public final Setting<Double> scale = this.ui
      .add(new meteordevelopment.meteorclient.settings.DoubleSetting.Builder().name("字体大小").min(0.0).sliderMax(6.0).defaultValue(1.0).build());
   private final Set<Item> items1Set = new HashSet<>(this.items1.get());
   private final Set<Item> items2Set = new HashSet<>(this.items2.get());
   private final Set<Item> blackListSet = new HashSet<>(this.blackList.get());
   private final List<PlayerWarp> nonFriendPlayers = new ArrayList<>();
   private final List<PlayerWarp> friendPlayers = new ArrayList<>();
   private final Map<Item, ItemWarp> items1Map = new HashMap<>();
   private final Map<Item, ItemWarp> items2Map = new HashMap<>();
   private final Map<Item, ItemWarp> itemsMap = new HashMap<>();
   private final Map<EntityType<?>, Integer> entitysMap = new HashMap<>();
   private final Color lineRenderColor = new Color();
   private final Color fillRenderColor = new Color();
   private boolean renderFlag;
   private long startTime;
   private long prevTime;

   public EntityList() {
      super(Const.CATEGORY, "V实体列表", "显示实体列表, 可以按重要程度分组, 如红色为重点关注");
   }

   @Override
   public void onActivate() {
      this.renderFlag = true;
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (!Utils.isLoading()) {
         if (this.isActive()) {
            if (this.renderFlag) {
               this.renderFlag = false;
               this.clearLists();
               RegistryKey var2 = this.mc.player.getEntityWorld().getRegistryKey();
               Set var3;
               if (var2 == ServerWorld.NETHER) {
                  var3 = this.netherEntitys.get();
               } else if (var2 == ServerWorld.OVERWORLD) {
                  var3 = this.entitys.get();
               } else {
                  var3 = this.endEntitys.get();
               }

               Vec3d var4 = HePosUtils.getCameraPos();

               for (Entity var6 : this.mc.world.getEntities()) {
                  if (var6 instanceof ItemEntity var7) {
                     this.handleItemEntity(var6, var4, var7);
                  } else {
                     this.handleEntity(var6, var4, var3);
                  }
               }

               double var9 = this.yOffset.get().intValue();
               int var14 = this.playerLimit.get();
               var9 = this.drawPlayers(this.nonFriendPlayers, null, var9, var14);
               if (this.nonFriendPlayers.size() < var14) {
                  int var8 = var14 - this.nonFriendPlayers.size();
                  var9 = this.drawPlayers(this.friendPlayers, Config.get().friendColor.get().copy(), var9, var8);
               }

               var9 = this.drawItems(this.items1Map, this.items1Color.get(), var9);
               var9 = this.drawItems(this.items2Map, this.items2Color.get(), var9);
               var9 = this.drawItems(this.itemsMap, this.itemsColor.get(), var9);
               this.drawEntities(this.entitysMap, this.entitysColor.get(), var9);
               this.checkNotifications();
               this.renderFlag = true;
            }
         }
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (!Utils.isLoading()) {
         if (this.renderImportantItems.get()) {
            SettingColor var2 = this.items1Color.get();
            this.lineRenderColor.set(var2);
            this.fillRenderColor.set(var2).a((int)(var2.a * this.fillOpacity.get()));

            for (Entity var4 : this.mc.world.getEntities()) {
               if (var4 instanceof ItemEntity var5) {
                  Item var6 = var5.getStack().getItem();
                  if (this.items1Set.contains(var6) && !this.blackListSet.contains(var6)) {
                     double var7 = MathHelper.lerp(event.tickDelta, var4.lastRenderX, var4.getX()) - var4.getX();
                     double var9 = MathHelper.lerp(event.tickDelta, var4.lastRenderY, var4.getY()) - var4.getY();
                     double var11 = MathHelper.lerp(event.tickDelta, var4.lastRenderZ, var4.getZ()) - var4.getZ();
                     Box var13 = var4.getBoundingBox();
                     event.renderer
                        .box(
                           var7 + var13.minX,
                           var9 + var13.minY,
                           var11 + var13.minZ,
                           var7 + var13.maxX,
                           var9 + var13.maxY,
                           var11 + var13.maxZ,
                           this.fillRenderColor,
                           this.lineRenderColor,
                           this.renderMode.get(),
                           0
                        );
                     if (this.connectionLine.get() && !this.mc.options.hudHidden) {
                        double var14 = var13.maxY - var13.minY;
                        event.renderer
                           .line(
                              RenderUtils.center.x,
                              RenderUtils.center.y,
                              RenderUtils.center.z,
                              var4.getX() + var7,
                              var4.getY() + var9 + var14 / 2.0,
                              var4.getZ() + var11,
                              this.lineRenderColor
                           );
                     }
                  }
               }
            }
         }
      }
   }

   private void handleEntity(Entity entity, Vec3d cameraPos, Set<EntityType<?>> displayEntities) {
      EntityType var4 = entity.getType();
      if (displayEntities.contains(var4)) {
         if (var4 == EntityType.PLAYER) {
            if (entity != this.mc.player && this.nonFriendPlayers.size() + this.nonFriendPlayers.size() < this.playerLimit.get()) {
               PlayerEntity var5 = (PlayerEntity)entity;
               String var6 = var5.getName().getString();
               Item var7 = this.getArmorType(var5);
               float var8 = (float)cameraPos.distanceTo(entity.getEntityPos());
               PlayerWarp var9 = new PlayerWarp(var6, var7, var8);
               boolean var10 = Friends.get().get(var6) != null;
               if (var10) {
                  this.friendPlayers.add(var9);
               } else {
                  this.nonFriendPlayers.add(var9);
               }
            }
         } else if (this.entitysMap.containsKey(var4) || this.entitysMap.size() < this.otherItemsLimit.get()) {
            Integer var11 = this.entitysMap.getOrDefault(var4, 0);
            this.entitysMap.put(var4, var11 + 1);
         }
      }
   }

   private void handleItemEntity(Entity entity, Vec3d cameraPos, ItemEntity itemEntity) {
      ItemStack var4 = itemEntity.getStack();
      Item var5 = var4.getItem();
      if (!this.blackListSet.contains(var5)) {
         Map<Item, ItemWarp> var6;
         if (this.items1Set.contains(var5)) {
            var6 = this.items1Map;
         } else if (this.items2Set.contains(var5)) {
            var6 = this.items2Map;
         } else {
            var6 = this.itemsMap;
         }

         ItemWarp var7 = var6.computeIfAbsent(var5, var0 -> new ItemWarp());
         var7.setItem(var5);
         var7.setCount(var7.getCount() + var4.getCount());
         float var8 = (float)cameraPos.distanceTo(entity.getEntityPos());
         if (var8 < var7.getMinDistance()) {
            var7.setMinDistance(var8);
         }
      }
   }

   private void checkNotifications() {
      if (this.sendNotifications.get()) {
         long var1 = System.currentTimeMillis();
         if (this.items1Map.isEmpty()) {
            this.startTime = 0L;
         } else if (this.startTime == 0L) {
            this.startTime = var1;
         } else if (var1 - this.startTime > this.sendNotificationsCheckSeconds.get() * 1000
            && var1 - this.prevTime > this.sendNotificationsIntervalSeconds.get() * 1000) {
            this.info("捡东西啦");
            MeteorToast var3 = new meteordevelopment.meteorclient.utils.render.MeteorToast.Builder(this.title)
               .icon(Items.CHEST)
               .text("捡东西啦~")
               .build();
            this.mc.getToastManager().add(var3);
            this.prevTime = var1;
         }
      }
   }

   private double drawPlayers(List<PlayerWarp> players, Color color, double yPos, int limit) {
      if (players.isEmpty()) {
         return yPos;
      }

      players.sort((var0, var1) -> Float.compare(var0.getDistance(), var1.getDistance()));
      int var6 = Math.min(players.size(), limit);

      for (int var7 = 0; var7 < var6; var7++) {
         PlayerWarp var8 = (PlayerWarp)players.get(var7);
         Item var9 = var8.getItem();
         String var10;
         Color var11;
         if (var9 == Items.NETHERITE_BLOCK) {
            var10 = "合金甲";
            var11 = this.netheritePlayerColor.get();
         } else if (var9 == Items.DIAMOND_BLOCK) {
            var10 = "钻石甲";
            var11 = this.diamondPlayerColor.get();
         } else if (var9 == Items.AIR) {
            var10 = "裸奔";
            var11 = Color.WHITE;
         } else {
            var10 = "着甲";
            var11 = this.otherPlayerColor.get();
         }

         String var12 = String.format("[%s] %s %.1fm", var10, var8.getName(), var8.getDistance());
         Color var13 = color != null ? color : var11;
         this.drawText(var12, var13, yPos);
         yPos += this.lineHeight.get().intValue() * this.scale.get();
      }

      return yPos;
   }

   private double drawItems(Map<Item, ItemWarp> map, Color color, double yPos) {
      if (map.isEmpty()) {
         return yPos;
      }

      for (ItemWarp var6 : map.values()) {
         String var7 = Names.get(var6.getItem());
         String var8 = String.format("%s x%s  (%.1f m)", var7, var6.getCount(), var6.getMinDistance());
         this.drawText(var8, color, yPos);
         yPos += this.lineHeight.get().intValue() * this.scale.get();
      }

      return yPos;
   }

   private double drawEntities(Map<EntityType<?>, Integer> map, Color color, double yPos) {
      if (map.isEmpty()) {
         return yPos;
      }

      for (Entry var6 : map.entrySet()) {
         String var7 = Names.get((EntityType<?>)var6.getKey());
         String var8 = String.format("%s x%s", var7, var6.getValue());
         this.drawText(var8, color, yPos);
         yPos += this.lineHeight.get().intValue() * this.scale.get();
      }

      return yPos;
   }

   private void drawText(String text, Color color, double yPos) {
      TextRenderer var5 = TextRenderer.get();
      var5.begin(this.scale.get());
      int var6;
      if (this.displaySide.get() == DisplaySide.Right) {
         int var7 = (int)var5.getWidth(text);
         var6 = this.mc.getWindow().getWidth() - var7 - this.xOffset.get();
      } else {
         var6 = this.xOffset.get();
      }

      var5.render(text, var6, yPos, color, false);
      var5.end();
   }

   private Item getArmorType(PlayerEntity playerEntity) {
      Item var2 = playerEntity.getEquippedStack(EquipmentSlot.HEAD).getItem();
      Item var3 = playerEntity.getEquippedStack(EquipmentSlot.CHEST).getItem();
      Item var4 = playerEntity.getEquippedStack(EquipmentSlot.LEGS).getItem();
      Item var5 = playerEntity.getEquippedStack(EquipmentSlot.FEET).getItem();
      if (HeItemUtils.allAir(var2, var3, var4, var5)) {
         return Items.AIR;
      } else if (HeItemUtils.isNetheriteArmor(var2)
         || HeItemUtils.isNetheriteArmor(var3)
         || HeItemUtils.isNetheriteArmor(var4)
         || HeItemUtils.isNetheriteArmor(var5)) {
         return Items.NETHERITE_BLOCK;
      } else {
         return !HeItemUtils.isDiamondArmor(var2)
               && !HeItemUtils.isDiamondArmor(var3)
               && !HeItemUtils.isDiamondArmor(var4)
               && !HeItemUtils.isDiamondArmor(var5)
            ? Items.DIAMOND
            : Items.DIAMOND_BLOCK;
      }
   }

   private void clearLists() {
      this.nonFriendPlayers.clear();
      this.friendPlayers.clear();
      this.items1Map.clear();
      this.items2Map.clear();
      this.itemsMap.clear();
      this.entitysMap.clear();
   }

   private void setItems1(List<Item> list) {
      this.items1Set.clear();
      this.items1Set.addAll(list);
   }

   private void setItems2(List<Item> list) {
      this.items2Set.clear();
      this.items2Set.addAll(this.items2.get());
   }

   private void setBlackList(List<Item> list) {
      this.blackListSet.clear();
      this.blackListSet.addAll(this.blackList.get());
   }
}
