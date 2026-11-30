package com.xiaohe66.mc.meteor.lotus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.ChunkIterator;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.block.enums.TrialSpawnerState;
import net.minecraft.block.spawner.MobSpawnerEntry;
import net.minecraft.block.spawner.MobSpawnerLogic;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.ChestMinecartEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.Palette;
import net.minecraft.world.chunk.WorldChunk;

public class ActivatedSpawnerDetector extends Module {
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   private final SettingGroup renderSettings = this.settings.createGroup("渲染");
   private final SettingGroup f = this.settings.createGroup("结构开关");
   private final SettingGroup g = this.settings.createGroup("位置记录");
   private final Setting<Boolean> detectTrialSpawners = this.f
      .add(((Builder)((Builder)((Builder)new Builder().name("试炼刷怪笼检测")).description("检测已激活的试炼刷怪笼")).defaultValue(true)).build());
   private final Setting<Boolean> showStructureSettings = this.f
      .add(((Builder)((Builder)((Builder)new Builder().name("显示更多结构开关")).description("展开或收起更多结构开关")).defaultValue(false)).build());
   private final Setting<Boolean> detectDungeons = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("地牢")).description("启用对地牢的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> detectMineshafts = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("废弃矿井")).description("启用对废弃矿井的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> detectBastions = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("堡垒遗迹")).description("启用对堡垒遗迹的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> detectMansions = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("林地府邸")).description("启用对林地府邸的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> detectNetherFortresses = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("下界要塞")).description("启用对下界要塞的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> detectStrongholds = this.f
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("要塞")).description("启用对要塞的检测")).defaultValue(true)).visible(this.showStructureSettings::get)).build());
   private final Setting<Boolean> chatFeedback = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("聊天反馈")).description("在聊天栏显示刷怪笼信息")).defaultValue(true)).build());
   private final Setting<Boolean> showCoordinates = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("显示坐标")).description("在聊天栏显示激活刷怪笼的坐标")).defaultValue(true)).build());
   private final Setting<Boolean> stashAlerts = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("藏匿点提示")).description("开启提醒你附近可能有藏匿物品的提示消息")).defaultValue(true)).build());
   private final Setting<Boolean> reduceStashSpam = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("减少藏匿点刷屏")).description("刷怪笼16格内没有储物方块时，不显示藏匿点提示")).defaultValue(true))
               .visible(this.stashAlerts::get))
            .build()
      );
   private final Setting<Boolean> detectAirDisturbances = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("空气扰动检测")).description("当刷怪笼周围空气有扰动时也判定为已激活（例如火把被放置后移除）。可能存在误报！")).defaultValue(false)).build());
   private final Setting<Boolean> ignoreAmethystGeodes = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("忽略紫晶洞")).description("刷怪笼附近有紫晶洞方块时跳过空气检测，以减少误报")).defaultValue(true)).visible(this.detectAirDisturbances::get))
            .build()
      );
   private final Setting<List<Block>> storageBlocks = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
                  .name("储物方块"))
               .description("判断是否在聊天提示和渲染时检查的储物方块"))
            .defaultValue(new Block[]{Blocks.CHEST, Blocks.BARREL, Blocks.HOPPER, Blocks.DISPENSER})
            .build()
      );
   private final Setting<Boolean> detectDisabledSpawners = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("停用刷怪笼检测")).description("检测被插上火把等发光方块的刷怪笼")).defaultValue(true)).build());
   public final Setting<Integer> torchScanDistance = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("火把扫描距离"))
                     .description("以刷怪笼为中心扫描发光方块的距离"))
                  .defaultValue(1))
               .min(1)
               .sliderRange(1, 10)
               .visible(this.detectDisabledSpawners::get))
            .build()
      );
   private final Setting<Boolean> reduceRenderSpam = this.renderSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("减少渲染刷屏")).description("刷怪笼范围内没有储物方块时，不渲染大框")).defaultValue(true)).build());
   public final Setting<Integer> renderDistanceChunks = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("渲染距离(区块)"))
                  .description("渲染检测到的刷怪笼时，距离玩家的区块数"))
               .defaultValue(32))
            .min(6)
            .sliderRange(6, 1024)
            .build()
      );
   private final Setting<Boolean> evictDistantCache = this.renderSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("移除超出渲染距离的缓存")).description("缓存的方块坐标超出渲染距离时将其移除")).defaultValue(true)).build());
   private final Setting<Boolean> drawTracers = this.renderSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("追踪线")).description("显示指向刷怪笼的追踪线")).defaultValue(true)).build());
   private final Setting<Boolean> nearestSpawnerTracerOnly = this.renderSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("仅最近刷怪笼追踪线")).description("只显示一条指向最近刷怪笼的追踪线")).defaultValue(false)).build());
   private final Setting<ShapeMode> shapeMode = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("形状模式"))
                  .description("形状的渲染方式"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> spawnerSideColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("刷怪笼侧面颜色"))
                  .description("激活刷怪笼的颜色"))
               .defaultValue(new SettingColor(251, 5, 5, 70))
               .visible(() -> this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> spawnerLineColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("刷怪笼线条颜色"))
                  .description("激活刷怪笼的颜色"))
               .defaultValue(new SettingColor(251, 5, 5, 235))
               .visible(() -> this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both || (Boolean)this.drawTracers.get()))
            .build()
      );
   private final Setting<SettingColor> trialSpawnerSideColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("试炼刷怪笼侧面颜色"))
                  .description("激活试炼刷怪笼的颜色"))
               .defaultValue(new SettingColor(255, 100, 0, 70))
               .visible(() -> (Boolean)this.detectTrialSpawners.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<SettingColor> trialSpawnerLineColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("试炼刷怪笼线条颜色"))
                  .description("激活试炼刷怪笼的颜色"))
               .defaultValue(new SettingColor(255, 100, 0, 235))
               .visible(() -> (Boolean)this.detectTrialSpawners.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both || (Boolean)this.drawTracers.get())))
            .build()
      );
   private final Setting<SettingColor> disabledSpawnerSideColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("停用刷怪笼侧面颜色"))
                  .description("被插上火把的刷怪笼的颜色"))
               .defaultValue(new SettingColor(251, 5, 251, 70))
               .visible(() -> (Boolean)this.detectDisabledSpawners.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<SettingColor> disabledSpawnerLineColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("停用刷怪笼线条颜色"))
                  .description("被插上火把的刷怪笼的颜色"))
               .defaultValue(new SettingColor(251, 5, 251, 235))
               .visible(() -> (Boolean)this.detectDisabledSpawners.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<Boolean> renderSpawnerRange = this.renderSettings
      .add(((Builder)((Builder)((Builder)new Builder().name("刷怪笼范围渲染")).description("渲染刷怪笼的大致激活范围")).defaultValue(true)).build());
   private final Setting<SettingColor> spawnerRangeSideColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("刷怪笼范围侧面颜色"))
                  .description("刷怪笼激活范围的颜色"))
               .defaultValue(new SettingColor(5, 178, 251, 30))
               .visible(() -> (Boolean)this.renderSpawnerRange.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<SettingColor> spawnerRangeLineColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("刷怪笼范围线条颜色"))
                  .description("刷怪笼激活范围的颜色"))
               .defaultValue(new SettingColor(5, 178, 251, 155))
               .visible(() -> (Boolean)this.renderSpawnerRange.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<SettingColor> trialRangeSideColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("试炼刷怪笼范围侧面颜色"))
                  .description("试炼刷怪笼激活范围的颜色"))
               .defaultValue(new SettingColor(150, 178, 251, 30))
               .visible(() -> (Boolean)this.detectTrialSpawners.get() && (Boolean)this.renderSpawnerRange.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<SettingColor> trialRangeLineColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("试炼刷怪笼范围线条颜色"))
                  .description("试炼刷怪笼激活范围的颜色"))
               .defaultValue(new SettingColor(150, 178, 251, 155))
               .visible(() -> (Boolean)this.detectTrialSpawners.get() && (Boolean)this.renderSpawnerRange.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both)))
            .build()
      );
   private final Setting<Boolean> recordPositions = this.g
      .add(((Builder)((Builder)((Builder)new Builder().name("启用位置记录")).description("将检测到的刷怪笼位置记录到 csv 文件以及本设置菜单的表格中")).defaultValue(false)).build());
   private static final Color color = new Color(0, 0, 0, 0);
   private static final Set<Block> blocks = Set.of(
      Blocks.AMETHYST_BLOCK,
      Blocks.BUDDING_AMETHYST,
      Blocks.CALCITE,
      Blocks.SMOOTH_BASALT,
      Blocks.AMETHYST_CLUSTER,
      Blocks.LARGE_AMETHYST_BUD,
      Blocks.MEDIUM_AMETHYST_BUD,
      Blocks.SMALL_AMETHYST_BUD
   );
   private static final Set<Block> blocks2 = Set.of(
      Blocks.TORCH,
      Blocks.SOUL_TORCH,
      Blocks.REDSTONE_TORCH,
      Blocks.JACK_O_LANTERN,
      Blocks.GLOWSTONE,
      Blocks.SHROOMLIGHT,
      Blocks.OCHRE_FROGLIGHT,
      Blocks.PEARLESCENT_FROGLIGHT,
      Blocks.SEA_LANTERN,
      Blocks.LANTERN,
      Blocks.SOUL_LANTERN,
      Blocks.CAMPFIRE,
      Blocks.SOUL_CAMPFIRE
   );
   private final Set<BlockPos> positions = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> positions2 = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> positions3 = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> positions4 = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> positions5 = Collections.synchronizedSet(new HashSet<>());
   private BlockPos blockPos = null;
   private final List<BlockPosBo> blockPosBoList = new ArrayList<>();
   private final Set<BlockPos> positions6 = new HashSet<>();
   private static final Map<EntityType<?>, SpawnerType> spawnerTypeByEntityType = new HashMap<>();

   public ActivatedSpawnerDetector() {
      super(Const.category, "H刷怪笼激活检测", "检测曾被玩家接近过的刷怪笼，可用于寻找地牢、废弃矿井等地方的玩家藏匿点。");
   }

   public void onActivate() {
      this.g();
      this.c();
   }

   @EventHandler
   private void onPreTick(Pre event) {
      if (this.mc.world != null && this.mc.player != null) {
         Set<WorldChunk> worldChunkSet = this.a();

         for (WorldChunk worldChunk : worldChunkSet) {
            for (BlockEntity blockEntity : new ArrayList<>(worldChunk.getBlockEntities().values())) {
               if (blockEntity instanceof MobSpawnerBlockEntity mobSpawnerBlockEntity) {
                  this.a(worldChunk, mobSpawnerBlockEntity);
               } else if (blockEntity instanceof TrialSpawnerBlockEntity trialSpawnerBlockEntity) {
                  this.a(trialSpawnerBlockEntity);
               }
            }
         }

         if ((Boolean)this.nearestSpawnerTracerOnly.get()) {
            this.blockPos = this.b();
         }

         if ((Boolean)this.evictDistantCache.get()) {
            this.a(worldChunkSet);
         }
      }
   }

   private EntityType<?> a(MobSpawnerLogic mobSpawnerLogic) {
      MobSpawnerEntry mobSpawnerEntry = mobSpawnerLogic.spawnEntry;
      if (mobSpawnerEntry == null) {
         return null;
      } else {
         NbtCompound nbtCompound = mobSpawnerEntry.getNbt();
         NbtElement nbtElement = nbtCompound == null ? null : nbtCompound.get("id");
         return nbtElement == null ? null : nbtElement.asString().map(Identifier::tryParse).<EntityType<?>>flatMap(Registries.ENTITY_TYPE::getOptionalValue).orElse(null);
      }
   }

   private String a(SpawnerType spawnerType, EntityType<?> entityType, BlockPos blockPos2) {
      return switch (spawnerType) {
         case a -> entityType == EntityType.SPIDER && this.mc.world.getBlockState(blockPos2.down()).isOf(Blocks.BIRCH_PLANKS) && this.detectMansions.get()
            ? "林地府邸"
            : (this.detectDungeons.get() ? spawnerType.a() : null);
         case b -> this.detectMineshafts.get() ? spawnerType.a() : "";
         case c -> this.detectStrongholds.get() ? spawnerType.a() : "";
         case d -> this.detectNetherFortresses.get() ? spawnerType.a() : "";
         case e -> this.detectBastions.get() ? spawnerType.a() : "";
         case f -> "";
      };
   }

   private Set<WorldChunk> a() {
      HashSet elements = new HashSet();
      ChunkIterator chunkIterator = new ChunkIterator(false);

      while (chunkIterator.hasNext()) {
         if (chunkIterator.next() instanceof WorldChunk worldChunk) {
            elements.add(worldChunk);
         }
      }

      return elements;
   }

   private boolean a(BlockPos blockPos2) {
      return this.positions2.contains(blockPos2) || this.positions3.contains(blockPos2) || this.positions4.contains(blockPos2) || this.positions5.contains(blockPos2);
   }

   private void a(WorldChunk worldChunk, MobSpawnerBlockEntity mobSpawnerBlockEntity) {
      BlockPos position = mobSpawnerBlockEntity.getPos();
      if (!this.a(position)) {
         MobSpawnerLogic mobSpawnerLogic = mobSpawnerBlockEntity.getLogic();
         EntityType entityType = this.a(mobSpawnerLogic);
         SpawnerType spawnerType = entityType == null ? null : spawnerTypeByEntityType.getOrDefault(entityType, SpawnerType.f);
         boolean condition = false;
         if ((Boolean)this.detectAirDisturbances.get() && (mobSpawnerLogic.spawnDelay == 20 || mobSpawnerLogic.spawnDelay == 0)) {
            if (spawnerType != null && spawnerType.b() != null && !this.positions.contains(position) && !this.a(worldChunk, position) && this.a(position, spawnerType.b())) {
               condition = this.b(spawnerType, entityType, position);
            }

            this.positions.add(position);
         } else if (mobSpawnerLogic.spawnDelay != 20) {
            if (this.mc.world.getRegistryKey() == World.NETHER && mobSpawnerLogic.spawnDelay == 0) {
               return;
            }

            condition = this.b(spawnerType == null ? SpawnerType.f : spawnerType, entityType, position);
         }

         if (condition) {
            this.b(position);
         }
      }
   }

   private void a(TrialSpawnerBlockEntity trialSpawnerBlockEntity) {
      if ((Boolean)this.detectTrialSpawners.get()) {
         BlockPos position = trialSpawnerBlockEntity.getPos();
         if (!this.a(position)) {
            if (trialSpawnerBlockEntity.getSpawnerState() != TrialSpawnerState.WAITING_FOR_PLAYERS) {
               if ((Boolean)this.chatFeedback.get()) {
                  if ((Boolean)this.showCoordinates.get()) {
                     this.info("§cASD§r | 检测到激活的§c试炼§r刷怪笼！坐标: " + position.toShortString(), new Object[0]);
                  } else {
                     this.info("§cASD§r | 检测到激活的§c试炼§r刷怪笼！", new Object[0]);
                  }
               }

               this.positions3.add(position);
               boolean condition = this.a(position, 14);
               if (!condition && (Boolean)this.reduceRenderSpam.get()) {
                  this.positions5.add(position);
               }

               this.a(condition);
               if ((Boolean)this.recordPositions.get()) {
                  this.e(position);
               }
            }
         }
      }
   }

   private boolean b(SpawnerType spawnerType, EntityType<?> entityType, BlockPos blockPos2) {
      if (!(Boolean)this.chatFeedback.get()) {
         return false;
      } else {
         String text = this.a(spawnerType, entityType, blockPos2);
         boolean condition = false;
         if (text != null) {
            this.positions2.add(blockPos2);
            String empty = text.isEmpty() ? "刷怪笼" : "§c" + text + "§r刷怪笼";
            if ((Boolean)this.showCoordinates.get()) {
               this.info("§cASD§r | 检测到激活的" + empty + "！坐标: " + blockPos2.toShortString(), new Object[0]);
            } else {
               this.info("§cASD§r | 检测到激活的" + empty + "！", new Object[0]);
            }

            condition = true;
         }

         if ((Boolean)this.recordPositions.get()) {
            this.e(blockPos2);
         }

         return condition;
      }
   }

   private void b(BlockPos blockPos2) {
      if ((Boolean)this.detectDisabledSpawners.get()) {
         this.c(blockPos2);
      }

      boolean condition = this.a(blockPos2, 16);
      if (!condition && (Boolean)this.reduceRenderSpam.get()) {
         this.positions5.add(blockPos2);
      }

      this.a(condition);
   }

   private void a(boolean condition) {
      if ((Boolean)this.chatFeedback.get() && (Boolean)this.stashAlerts.get() && (condition || !(Boolean)this.reduceStashSpam.get())) {
         this.error("刷怪笼附近的储物容器中可能藏有物品！", new Object[0]);
      }
   }

   private void c(BlockPos blockPos2) {
      int number = (Integer)this.torchScanDistance.get();

      for (BlockPos blockPos3 : BlockPos.iterate(blockPos2.add(-number, -number, -number), blockPos2.add(number, number, number))) {
         if (blocks2.contains(this.mc.world.getBlockState(blockPos3).getBlock())) {
            this.positions4.add(blockPos2);
            if ((Boolean)this.chatFeedback.get()) {
               this.warning("该刷怪笼附近有火把或其他发光方块！", new Object[0]);
            }

            return;
         }
      }
   }

   private boolean a(BlockPos blockPos2, OffsetRegion offsetRegion) {
      boolean condition = false;
      boolean condition2 = false;
      BlockPos blockPos3 = blockPos2.add(offsetRegion.b(), offsetRegion.c(), offsetRegion.d());
      BlockPos blockPos4 = blockPos2.add(offsetRegion.e(), offsetRegion.f(), offsetRegion.g());

      for (BlockPos blockPos5 : BlockPos.iterate(blockPos3, blockPos4)) {
         Block block = this.mc.world.getBlockState(blockPos5).getBlock();
         if (block == Blocks.AIR) {
            condition = true;
         } else if (block == Blocks.CAVE_AIR) {
            condition2 = true;
         }

         if (condition && condition2) {
            return true;
         }
      }

      return false;
   }

   private boolean a(WorldChunk worldChunk, BlockPos blockPos2) {
      if (!(Boolean)this.ignoreAmethystGeodes.get()) {
         return false;
      } else if (!this.a(worldChunk, Math.min(worldChunk.getSectionArray().length, 20))) {
         return false;
      } else {
         for (BlockPos blockPos3 : BlockPos.iterate(blockPos2.add(-5, -5, -5), blockPos2.add(5, 5, 5))) {
            if (blocks.contains(this.mc.world.getBlockState(blockPos3).getBlock())) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean a(WorldChunk worldChunk, int number) {
      ChunkSection[] chunkSectionArray = worldChunk.getSectionArray();

      for (int index = 0; index < number; index++) {
         ChunkSection chunkSection = chunkSectionArray[index];
         if (!chunkSection.isEmpty()) {
            Palette palette = chunkSection.getBlockStateContainer().data.palette();

            for (int index2 = 0; index2 < palette.getSize(); index2++) {
               if (blocks.contains(((BlockState)palette.get(index2)).getBlock())) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean a(BlockPos blockPos2, int number) {
      for (BlockPos blockPos3 : BlockPos.iterate(blockPos2.add(-number, -number, -number), blockPos2.add(number, number, number))) {
         if (((List)this.storageBlocks.get()).contains(this.mc.world.getBlockState(blockPos3).getBlock())) {
            return true;
         }

         Box bounds = new Box(blockPos3);
         List items = this.mc.world.getEntitiesByClass(ChestMinecartEntity.class, bounds, value -> true);
         if (!items.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private BlockPos b() {
      try {
         HashSet<BlockPos> positions7 = new HashSet<>();
         positions7.addAll(this.positions2);
         positions7.addAll(this.positions4);
         positions7.addAll(this.positions3);
         BlockPos blockPos2 = null;
         double decimalValue = Double.MAX_VALUE;

         for (BlockPos blockPos3 : positions7) {
            double decimalValue2 = blockPos3.getX() - this.mc.player.getBlockX();
            double decimalValue3 = blockPos3.getZ() - this.mc.player.getBlockZ();
            double decimalValue4 = decimalValue2 * decimalValue2 + decimalValue3 * decimalValue3;
            if (decimalValue4 < decimalValue) {
               decimalValue = decimalValue4;
               blockPos2 = blockPos3;
            }
         }

         return blockPos2;
      } catch (Exception exception) {
         return null;
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         if (((SettingColor)this.spawnerSideColor.get()).a > 5
            || ((SettingColor)this.spawnerLineColor.get()).a > 5
            || ((SettingColor)this.spawnerRangeSideColor.get()).a > 5
            || ((SettingColor)this.spawnerRangeLineColor.get()).a > 5) {
            this.a(event, this.positions2, 16, true, (SettingColor)this.spawnerSideColor.get(), (SettingColor)this.spawnerLineColor.get(), (SettingColor)this.spawnerRangeSideColor.get(), (SettingColor)this.spawnerRangeLineColor.get());
            this.a(
               event,
               this.positions3,
               14,
               (Boolean)this.detectTrialSpawners.get(),
               (SettingColor)this.trialSpawnerSideColor.get(),
               (SettingColor)this.trialSpawnerLineColor.get(),
               (SettingColor)this.trialRangeSideColor.get(),
               (SettingColor)this.trialRangeLineColor.get()
            );
         }
      }
   }

   private void a(Render3DEvent event, Set<BlockPos> positions7, int number, boolean condition, SettingColor color2, SettingColor color3, SettingColor color4, SettingColor color5) {
      synchronized (positions7) {
         for (BlockPos blockPos2 : positions7) {
            if (this.d(blockPos2)) {
               boolean condition2 = (Boolean)this.renderSpawnerRange.get() && condition && (!(Boolean)this.reduceRenderSpam.get() || !this.positions5.contains(blockPos2));
               if (condition2) {
                  Box bounds = new Box(
                     blockPos2.getX() - number, blockPos2.getY() - number, blockPos2.getZ() - number, blockPos2.getX() + number + 1, blockPos2.getY() + number + 1, blockPos2.getZ() + number + 1
                  );
                  event.renderer.box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ, color4, color5, (ShapeMode)this.shapeMode.get(), 0);
               }

               boolean containsValue = this.positions4.contains(blockPos2);
               Object value = containsValue ? (Color)this.disabledSpawnerSideColor.get() : color2;
               Object value2 = containsValue ? (Color)this.disabledSpawnerLineColor.get() : color3;
               this.a(event, new Box(blockPos2), (Color)value, (Color)value2);
            }
         }
      }

      if ((Boolean)this.nearestSpawnerTracerOnly.get() && this.blockPos != null) {
         this.a(event, color2, color3);
      }
   }

   private void a(Render3DEvent event, Box bounds, Color color2, Color color3) {
      if ((Boolean)this.drawTracers.get() && !(Boolean)this.nearestSpawnerTracerOnly.get()) {
         this.a(event, bounds, color3);
      }

      event.renderer.box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ, color2, color, (ShapeMode)this.shapeMode.get(), 0);
   }

   private void a(Render3DEvent event, Color color2, Color color3) {
      Box bounds = new Box(this.blockPos.getX(), this.blockPos.getY(), this.blockPos.getZ(), this.blockPos.getX(), this.blockPos.getY(), this.blockPos.getZ());
      if ((Boolean)this.drawTracers.get()) {
         this.a(event, bounds, color3);
      }

      event.renderer.box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ, color2, color, ShapeMode.Sides, 0);
   }

   private void a(Render3DEvent event, Box bounds, Color color2) {
      event.renderer
         .line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, bounds.minX + 0.5, (bounds.minY + bounds.maxY) / 2.0, bounds.minZ + 0.5, color2);
   }

   private void a(Set<WorldChunk> worldChunkSet) {
      this.positions.removeIf(value -> this.a(value, worldChunkSet));
      this.positions2.removeIf(value2 -> this.a(value2, worldChunkSet));
      this.positions4.removeIf(value3 -> this.a(value3, worldChunkSet));
      this.positions3.removeIf(value4 -> this.a(value4, worldChunkSet));
      this.positions5.removeIf(value5 -> this.a(value5, worldChunkSet));
   }

   private boolean a(BlockPos blockPos2, Set<WorldChunk> worldChunkSet) {
      assert this.mc.world != null;

      return !worldChunkSet.contains(this.mc.world.getChunk(blockPos2));
   }

   private boolean d(BlockPos blockPos2) {
      BlockPos blockPos3 = new BlockPos(this.mc.player.getBlockX(), blockPos2.getY(), this.mc.player.getBlockZ());
      return blockPos3.isWithinDistance(blockPos2, (Integer)this.renderDistanceChunks.get() * 16);
   }

   public WWidget getWidget(GuiTheme guiTheme) {
      this.blockPosBoList.sort(Comparator.comparingInt(blockPosBo -> blockPosBo.y));
      WVerticalList wVerticalList = guiTheme.verticalList();
      WButton wButton = (WButton)wVerticalList.add(guiTheme.button("清除已记录的坐标")).widget();
      WTable wTable = new WTable();
      if (!this.blockPosBoList.isEmpty()) {
         wVerticalList.add(wTable);
      }

      wButton.action = () -> {
         this.blockPosBoList.clear();
         this.positions6.clear();
         wTable.clear();
         this.e();
         this.d();
      };
      this.a(guiTheme, wTable);
      return wVerticalList;
   }

   private void a(GuiTheme guiTheme, WTable wTable) {
      ArrayList items = new ArrayList();

      for (BlockPosBo blockPosBo : this.blockPosBoList) {
         if (!items.contains(blockPosBo)) {
            items.add(blockPosBo);
            wTable.add(guiTheme.label("坐标: " + blockPosBo.x + ", " + blockPosBo.y + ", " + blockPosBo.z));
            WButton wButton = (WButton)wTable.add(guiTheme.button("前往")).widget();
            wButton.action = () -> PathManagers.get().moveTo(new BlockPos(blockPosBo.x, blockPosBo.y, blockPosBo.z), true);
            WMinus wMinus = (WMinus)wTable.add(guiTheme.minus()).widget();
            wMinus.action = () -> {
               this.blockPosBoList.remove(blockPosBo);
               this.positions6.remove(new BlockPos(blockPosBo.x, blockPosBo.y, blockPosBo.z));
               wTable.clear();
               this.a(guiTheme, wTable);
               this.e();
               this.d();
            };
            wTable.row();
         }
      }
   }

   private void c() {
      Path path = this.f().resolve("spawners.json");
      boolean condition = false;
      if (Files.exists(path)) {
         try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            List<BlockPosBo> blockPosBoList2 = (List<BlockPosBo>)GsonUtils.GSON.fromJson(bufferedReader, new ActivatedSpawnerTypeToken(this).getType());
            if (blockPosBoList2 != null) {
               this.blockPosBoList.addAll(blockPosBoList2);

               for (BlockPosBo blockPosBo : blockPosBoList2) {
                  this.positions6.add(new BlockPos(blockPosBo.x, blockPosBo.y, blockPosBo.z));
               }

               condition = true;
            }
         } catch (Exception exception) {
         }
      }

      if (!condition) {
         path = this.f().resolve("spawners.csv");
         if (Files.exists(path)) {
            try (BufferedReader bufferedReader2 = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
               bufferedReader2.readLine();

               String text;
               while ((text = bufferedReader2.readLine()) != null) {
                  String[] texts = text.split(",");
                  BlockPosBo blockPosBo2 = new BlockPosBo(Integer.parseInt(texts[0]), Integer.parseInt(texts[1]), Integer.parseInt(texts[2]));
                  this.blockPosBoList.add(blockPosBo2);
                  this.positions6.add(new BlockPos(blockPosBo2.x, blockPosBo2.y, blockPosBo2.z));
               }
            } catch (Exception exception2) {
            }
         }
      }
   }

   private void e(BlockPos blockPos2) {
      if (!this.positions6.contains(blockPos2)) {
         this.positions6.add(blockPos2);
         this.blockPosBoList.add(new BlockPosBo(blockPos2.getX(), blockPos2.getY(), blockPos2.getZ()));
         this.e();
         this.d();
      }
   }

   private void d() {
      try {
         Path path = this.f().resolve("spawners.csv");
         Files.createDirectories(path.getParent());

         try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            bufferedWriter.write("X,Y,Z\n");

            for (BlockPosBo blockPosBo : this.blockPosBoList) {
               blockPosBo.a(bufferedWriter);
            }
         }
      } catch (Exception exception) {
      }
   }

   private void e() {
      try {
         Path path = this.f().resolve("spawners.json");
         Files.createDirectories(path.getParent());

         try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GsonUtils.GSON.toJson(this.blockPosBoList, bufferedWriter);
         }
      } catch (Exception exception) {
      }
   }

   private Path f() {
      return Const.path.resolve("spawner").resolve(a(LotusUtils.b())).resolve(a(LotusUtils.a()));
   }

   private static String a(String text) {
      return text.replaceAll("[\\\\/:*?\"<>|]", "_");
   }

   public void onDeactivate() {
      this.g();
   }

   @EventHandler
   private void onScreenOpen(OpenScreenEvent event) {
      if (event.screen instanceof DisconnectedScreen || event.screen instanceof LevelLoadingScreen) {
         this.g();
      }
   }

   @EventHandler
   private void onGameLeft(GameLeftEvent event) {
      this.g();
   }

   private void g() {
      this.positions.clear();
      this.positions2.clear();
      this.positions4.clear();
      this.positions5.clear();
      this.positions3.clear();
      this.blockPos = null;
   }

   static {
      for (SpawnerType spawnerType : SpawnerType.values()) {
         for (EntityType entityType : spawnerType.c()) {
            spawnerTypeByEntityType.put(entityType, spawnerType);
         }
      }
   }
}
