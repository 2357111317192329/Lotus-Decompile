package com.xiaohe66.mc.meteor.lotus.modules;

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
import com.google.common.reflect.TypeToken;
import com.xiaohe66.mc.meteor.lotus.bo.BlockPosBo;
import com.xiaohe66.mc.meteor.lotus.bo.OffsetRegion;
import com.xiaohe66.mc.meteor.lotus.bo.SpawnerType;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.GsonUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Writer;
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

public class ActivatedSpawnerDetector extends Module {
   private final SettingGroup sgStructure = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("渲染");
   private final SettingGroup sgStructureToggles = this.settings.createGroup("结构开关");
   private final SettingGroup sgRecord = this.settings.createGroup("位置记录");
   private final Setting<Boolean> trialSpawnerDetection = this.sgStructureToggles
      .add(new Builder().name("试炼刷怪笼检测").description("检测已激活的试炼刷怪笼").defaultValue(true).build());
   private final Setting<Boolean> showMoreStructureToggles = this.sgStructureToggles
      .add(new Builder().name("显示更多结构开关").description("展开或收起更多结构开关").defaultValue(false).build());
   private final Setting<Boolean> dungeonEnabled = this.sgStructureToggles
      .add(new Builder().name("地牢").description("启用对地牢的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> mineshaftEnabled = this.sgStructureToggles
      .add(new Builder().name("废弃矿井").description("启用对废弃矿井的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> bastionEnabled = this.sgStructureToggles
      .add(new Builder().name("堡垒遗迹").description("启用对堡垒遗迹的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> mansionEnabled = this.sgStructureToggles
      .add(new Builder().name("林地府邸").description("启用对林地府邸的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> netherFortressEnabled = this.sgStructureToggles
      .add(new Builder().name("下界要塞").description("启用对下界要塞的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> strongholdEnabled = this.sgStructureToggles
      .add(new Builder().name("要塞").description("启用对要塞的检测").defaultValue(true).visible(this.showMoreStructureToggles::get).build());
   private final Setting<Boolean> chatFeedback = this.sgStructure.add(new Builder().name("聊天反馈").description("在聊天栏显示刷怪笼信息").defaultValue(true).build());
   private final Setting<Boolean> showCoordinates = this.sgStructure.add(new Builder().name("显示坐标").description("在聊天栏显示激活刷怪笼的坐标").defaultValue(true).build());
   private final Setting<Boolean> stashHint = this.sgStructure.add(new Builder().name("藏匿点提示").description("开启提醒你附近可能有藏匿物品的提示消息").defaultValue(true).build());
   private final Setting<Boolean> reduceStashSpam = this.sgStructure
      .add(new Builder().name("减少藏匿点刷屏").description("刷怪笼16格内没有储物方块时，不显示藏匿点提示").defaultValue(true).visible(this.stashHint::get).build());
   private final Setting<Boolean> airDisturbanceDetection = this.sgStructure
      .add(new Builder().name("空气扰动检测").description("当刷怪笼周围空气有扰动时也判定为已激活（例如火把被放置后移除）。可能存在误报！").defaultValue(false).build());
   private final Setting<Boolean> ignoreAmethystGeodes = this.sgStructure
      .add(new Builder().name("忽略紫晶洞").description("刷怪笼附近有紫晶洞方块时跳过空气检测，以减少误报").defaultValue(true).visible(this.airDisturbanceDetection::get).build());
   private final Setting<List<Block>> storageBlocks = this.sgStructure
      .add(
         new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
            .name("储物方块")
            .description("判断是否在聊天提示和渲染时检查的储物方块")
            .defaultValue(Blocks.CHEST, Blocks.BARREL, Blocks.HOPPER, Blocks.DISPENSER)
            .build()
      );
   private final Setting<Boolean> disabledSpawnerDetection = this.sgStructure
      .add(new Builder().name("停用刷怪笼检测").description("检测被插上火把等发光方块的刷怪笼").defaultValue(true).build());
   public final Setting<Integer> torchScanDistance = this.sgStructure
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("火把扫描距离")
            .description("以刷怪笼为中心扫描发光方块的距离")
            .defaultValue(1)
            .min(1)
            .sliderRange(1, 10)
            .visible(this.disabledSpawnerDetection::get)
            .build()
      );
   private final Setting<Boolean> reduceRenderSpam = this.sgRender
      .add(new Builder().name("减少渲染刷屏").description("刷怪笼范围内没有储物方块时，不渲染大框").defaultValue(true).build());
   public final Setting<Integer> renderDistance = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("渲染距离(区块)")
            .description("渲染检测到的刷怪笼时，距离玩家的区块数")
            .defaultValue(32)
            .min(6)
            .sliderRange(6, 1024)
            .build()
      );
   private final Setting<Boolean> removeOutOfRangeCache = this.sgRender
      .add(new Builder().name("移除超出渲染距离的缓存").description("缓存的方块坐标超出渲染距离时将其移除").defaultValue(true).build());
   private final Setting<Boolean> traceLines = this.sgRender.add(new Builder().name("追踪线").description("显示指向刷怪笼的追踪线").defaultValue(true).build());
   private final Setting<Boolean> nearestOnly = this.sgRender.add(new Builder().name("仅最近刷怪笼追踪线").description("只显示一条指向最近刷怪笼的追踪线").defaultValue(false).build());
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("形状模式"))
                  .description("形状的渲染方式"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> spawnerSideColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("刷怪笼侧面颜色")
            .description("激活刷怪笼的颜色")
            .defaultValue(new SettingColor(251, 5, 5, 70))
            .visible(() -> this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)
            .build()
      );
   private final Setting<SettingColor> spawnerLineColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("刷怪笼线条颜色")
            .description("激活刷怪笼的颜色")
            .defaultValue(new SettingColor(251, 5, 5, 235))
            .visible(() -> this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both || this.traceLines.get())
            .build()
      );
   private final Setting<SettingColor> trialSideColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("试炼刷怪笼侧面颜色")
            .description("激活试炼刷怪笼的颜色")
            .defaultValue(new SettingColor(255, 100, 0, 70))
            .visible(() -> this.trialSpawnerDetection.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> trialLineColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("试炼刷怪笼线条颜色")
            .description("激活试炼刷怪笼的颜色")
            .defaultValue(new SettingColor(255, 100, 0, 235))
            .visible(
               () -> this.trialSpawnerDetection.get()
                  && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both || this.traceLines.get())
            )
            .build()
      );
   private final Setting<SettingColor> disabledSideColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("停用刷怪笼侧面颜色")
            .description("被插上火把的刷怪笼的颜色")
            .defaultValue(new SettingColor(251, 5, 251, 70))
            .visible(() -> this.disabledSpawnerDetection.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> disabledLineColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("停用刷怪笼线条颜色")
            .description("被插上火把的刷怪笼的颜色")
            .defaultValue(new SettingColor(251, 5, 251, 235))
            .visible(() -> this.disabledSpawnerDetection.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> renderRange = this.sgRender.add(new Builder().name("刷怪笼范围渲染").description("渲染刷怪笼的大致激活范围").defaultValue(true).build());
   private final Setting<SettingColor> rangeSideColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("刷怪笼范围侧面颜色")
            .description("刷怪笼激活范围的颜色")
            .defaultValue(new SettingColor(5, 178, 251, 30))
            .visible(() -> this.renderRange.get() && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> rangeLineColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("刷怪笼范围线条颜色")
            .description("刷怪笼激活范围的颜色")
            .defaultValue(new SettingColor(5, 178, 251, 155))
            .visible(() -> this.renderRange.get() && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> trialRangeSideColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("试炼刷怪笼范围侧面颜色")
            .description("试炼刷怪笼激活范围的颜色")
            .defaultValue(new SettingColor(150, 178, 251, 30))
            .visible(
               () -> this.trialSpawnerDetection.get()
                  && this.renderRange.get()
                  && (this.shapeMode.get() == ShapeMode.Sides || this.shapeMode.get() == ShapeMode.Both)
            )
            .build()
      );
   private final Setting<SettingColor> trialRangeLineColor = this.sgRender
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("试炼刷怪笼范围线条颜色")
            .description("试炼刷怪笼激活范围的颜色")
            .defaultValue(new SettingColor(150, 178, 251, 155))
            .visible(
               () -> this.trialSpawnerDetection.get()
                  && this.renderRange.get()
                  && (this.shapeMode.get() == ShapeMode.Lines || this.shapeMode.get() == ShapeMode.Both)
            )
            .build()
      );
   private final Setting<Boolean> enablePositionRecord = this.sgRecord
      .add(new Builder().name("启用位置记录").description("将检测到的刷怪笼位置记录到 csv 文件以及本设置菜单的表格中").defaultValue(false).build());
   private static final Color TRANSPARENT = new Color(0, 0, 0, 0);
   private static final Set<Block> AMETHYST_BLOCKS = Set.of(
      Blocks.AMETHYST_BLOCK,
      Blocks.BUDDING_AMETHYST,
      Blocks.CALCITE,
      Blocks.SMOOTH_BASALT,
      Blocks.AMETHYST_CLUSTER,
      Blocks.LARGE_AMETHYST_BUD,
      Blocks.MEDIUM_AMETHYST_BUD,
      Blocks.SMALL_AMETHYST_BUD
   );
   private static final Set<Block> LIGHT_BLOCKS = Set.of(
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
   private final Set<BlockPos> airDisturbanceSet = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> detectedSpawners = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> trialSpawners = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> disabledSpawners = Collections.synchronizedSet(new HashSet<>());
   private final Set<BlockPos> noStorageSpawners = Collections.synchronizedSet(new HashSet<>());
   private BlockPos nearestSpawner = null;
   private final List<BlockPosBo> recordedPositions = new ArrayList<>();
   private final Set<BlockPos> recordedPositionSet = new HashSet<>();
   private static final Map<EntityType<?>, SpawnerType> ENTITY_TYPE_MAP = new HashMap<>();

   public ActivatedSpawnerDetector() {
      super(Const.CATEGORY, "H刷怪笼激活检测", "检测曾被玩家接近过的刷怪笼，可用于寻找地牢、废弃矿井等地方的玩家藏匿点。");
   }

   @Override
   public void onActivate() {
      this.clearAll();
      this.loadRecords();
   }

   @EventHandler
   private void onPreTick(Pre var1) {
      if (this.mc.world != null && this.mc.player != null) {
         Set<WorldChunk> var2 = this.getChunks();

         for (WorldChunk var4 : var2) {
            for (BlockEntity var6 : new ArrayList<>(var4.getBlockEntities().values())) {
               if (var6 instanceof MobSpawnerBlockEntity var7) {
                  this.checkSpawner(var4, var7);
               } else if (var6 instanceof TrialSpawnerBlockEntity var8) {
                  this.checkTrialSpawner(var8);
               }
            }
         }

         if (this.nearestOnly.get()) {
            this.nearestSpawner = this.getNearestSpawner();
         }

         if (this.removeOutOfRangeCache.get()) {
            this.cleanUp(var2);
         }
      }
   }

   private EntityType<?> getEntityType(MobSpawnerLogic spawner) {
      MobSpawnerEntry var2 = spawner.spawnEntry;
      if (var2 == null) {
         return null;
      }

      NbtCompound var3 = var2.getNbt();
      NbtElement var4 = var3 == null ? null : var3.get("id");
      return var4 == null ? null : var4.asString().map(Identifier::tryParse).<EntityType<?>>flatMap(Registries.ENTITY_TYPE::getOptionalValue).orElse(null);
   }

   private String getStructureName(SpawnerType spawnerType, EntityType<?> entityType, BlockPos pos) {
      return switch (spawnerType) {
         case DUNGEON -> entityType == EntityType.SPIDER
               && this.mc.world.getBlockState(pos.down()).isOf(Blocks.BIRCH_PLANKS)
               && this.mansionEnabled.get()
            ? "林地府邸"
            : (this.dungeonEnabled.get() ? spawnerType.getDisplayName() : null);
         case MINESHAFT -> this.mineshaftEnabled.get() ? spawnerType.getDisplayName() : "";
         case STRONGHOLD -> this.strongholdEnabled.get() ? spawnerType.getDisplayName() : "";
         case FORTRESS -> this.netherFortressEnabled.get() ? spawnerType.getDisplayName() : "";
         case BASTION -> this.bastionEnabled.get() ? spawnerType.getDisplayName() : "";
         case UNKNOWN -> "";
      };
   }

   private Set<WorldChunk> getChunks() {
      Set<WorldChunk> var1 = new HashSet<>();
      ChunkIterator var2 = new ChunkIterator(false);

      while (var2.hasNext()) {
         if (var2.next() instanceof WorldChunk var3) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private boolean isDetected(BlockPos pos) {
      return this.detectedSpawners.contains(pos)
         || this.trialSpawners.contains(pos)
         || this.disabledSpawners.contains(pos)
         || this.noStorageSpawners.contains(pos);
   }

   private void checkSpawner(WorldChunk chunk, MobSpawnerBlockEntity blockEntity) {
      BlockPos var3 = blockEntity.getPos();
      if (!this.isDetected(var3)) {
         MobSpawnerLogic var4 = blockEntity.getLogic();
         EntityType var5 = this.getEntityType(var4);
         SpawnerType var6 = var5 == null ? null : ENTITY_TYPE_MAP.getOrDefault(var5, SpawnerType.UNKNOWN);
         boolean var7 = false;
         if (this.airDisturbanceDetection.get() && (var4.spawnDelay == 20 || var4.spawnDelay == 0)) {
            if (var6 != null
               && var6.getRegion() != null
               && !this.airDisturbanceSet.contains(var3)
               && !this.isAmethystArea(chunk, var3)
               && this.hasAirMix(var3, var6.getRegion())) {
               var7 = this.reportActivated(var6, var5, var3);
            }

            this.airDisturbanceSet.add(var3);
         } else if (var4.spawnDelay != 20) {
            if (this.mc.world.getRegistryKey() == World.NETHER && var4.spawnDelay == 0) {
               return;
            }

            var7 = this.reportActivated(var6 == null ? SpawnerType.UNKNOWN : var6, var5, var3);
         }

         if (var7) {
            this.onActivated(var3);
         }
      }
   }

   private void checkTrialSpawner(TrialSpawnerBlockEntity blockEntity) {
      if (this.trialSpawnerDetection.get()) {
         BlockPos var2 = blockEntity.getPos();
         if (!this.isDetected(var2)) {
            if (blockEntity.getSpawnerState() != TrialSpawnerState.WAITING_FOR_PLAYERS) {
               if (this.chatFeedback.get()) {
                  if (this.showCoordinates.get()) {
                     this.info("§cASD§r | 检测到激活的§c试炼§r刷怪笼！坐标: " + var2.toShortString());
                  } else {
                     this.info("§cASD§r | 检测到激活的§c试炼§r刷怪笼！");
                  }
               }

               this.trialSpawners.add(var2);
               boolean var3 = this.hasStorageNearby(var2, 14);
               if (!var3 && this.reduceRenderSpam.get()) {
                  this.noStorageSpawners.add(var2);
               }

               this.stashMessage(var3);
               if (this.enablePositionRecord.get()) {
                  this.recordPosition(var2);
               }
            }
         }
      }
   }

   private boolean reportActivated(SpawnerType spawnerType, EntityType<?> entityType, BlockPos pos) {
      if (!this.chatFeedback.get()) {
         return false;
      }

      String var4 = this.getStructureName(spawnerType, entityType, pos);
      boolean var5 = false;
      if (var4 != null) {
         this.detectedSpawners.add(pos);
         String var6 = var4.isEmpty() ? "刷怪笼" : "§c" + var4 + "§r刷怪笼";
         if (this.showCoordinates.get()) {
            this.info("§cASD§r | 检测到激活的" + var6 + "！坐标: " + pos.toShortString());
         } else {
            this.info("§cASD§r | 检测到激活的" + var6 + "！");
         }

         var5 = true;
      }

      if (this.enablePositionRecord.get()) {
         this.recordPosition(pos);
      }

      return var5;
   }

   private void onActivated(BlockPos pos) {
      if (this.disabledSpawnerDetection.get()) {
         this.torchScan(pos);
      }

      boolean var2 = this.hasStorageNearby(pos, 16);
      if (!var2 && this.reduceRenderSpam.get()) {
         this.noStorageSpawners.add(pos);
      }

      this.stashMessage(var2);
   }

   private void stashMessage(boolean hasStorage) {
      if (this.chatFeedback.get() && this.stashHint.get() && (hasStorage || !this.reduceStashSpam.get())) {
         this.error("刷怪笼附近的储物容器中可能藏有物品！");
      }
   }

   private void torchScan(BlockPos pos) {
      int var2 = this.torchScanDistance.get();

      for (BlockPos var4 : BlockPos.iterate(pos.add(-var2, -var2, -var2), pos.add(var2, var2, var2))) {
         if (LIGHT_BLOCKS.contains(this.mc.world.getBlockState(var4).getBlock())) {
            this.disabledSpawners.add(pos);
            if (this.chatFeedback.get()) {
               this.warning("该刷怪笼附近有火把或其他发光方块！");
            }

            return;
         }
      }
   }

   private boolean hasAirMix(BlockPos pos, OffsetRegion region) {
      boolean var3 = false;
      boolean var4 = false;
      BlockPos var5 = pos.add(region.minX(), region.minY(), region.minZ());
      BlockPos var6 = pos.add(region.maxX(), region.maxY(), region.maxZ());

      for (BlockPos var8 : BlockPos.iterate(var5, var6)) {
         Block var9 = this.mc.world.getBlockState(var8).getBlock();
         if (var9 == Blocks.AIR) {
            var3 = true;
         } else if (var9 == Blocks.CAVE_AIR) {
            var4 = true;
         }

         if (var3 && var4) {
            return true;
         }
      }

      return false;
   }

   private boolean isAmethystArea(WorldChunk chunk, BlockPos pos) {
      if (!this.ignoreAmethystGeodes.get()) {
         return false;
      }

      if (!this.chunkHasAmethyst(chunk, Math.min(chunk.getSectionArray().length, 20))) {
         return false;
      }

      for (BlockPos var4 : BlockPos.iterate(pos.add(-5, -5, -5), pos.add(5, 5, 5))) {
         if (AMETHYST_BLOCKS.contains(this.mc.world.getBlockState(var4).getBlock())) {
            return true;
         }
      }

      return false;
   }

   private boolean chunkHasAmethyst(WorldChunk chunk, int sectionCount) {
      ChunkSection[] var3 = chunk.getSectionArray();

      for (int var4 = 0; var4 < sectionCount; var4++) {
         ChunkSection var5 = var3[var4];
         if (!var5.isEmpty()) {
            Palette var6 = var5.getBlockStateContainer().data.palette();

            for (int var7 = 0; var7 < var6.getSize(); var7++) {
               if (AMETHYST_BLOCKS.contains(((BlockState)var6.get(var7)).getBlock())) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean hasStorageNearby(BlockPos pos, int distance) {
      for (BlockPos var4 : BlockPos.iterate(pos.add(-distance, -distance, -distance), pos.add(distance, distance, distance))) {
         if (this.storageBlocks.get().contains(this.mc.world.getBlockState(var4).getBlock())) {
            return true;
         }

         Box var5 = new Box(var4);
         List var6 = this.mc.world.getEntitiesByClass(ChestMinecartEntity.class, var5, var0 -> true);
         if (!var6.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private BlockPos getNearestSpawner() {
      try {
         Set<BlockPos> var1 = new HashSet<>();
         var1.addAll(this.detectedSpawners);
         var1.addAll(this.disabledSpawners);
         var1.addAll(this.trialSpawners);
         BlockPos var2 = null;
         double var3 = 1.7976931348623157E308;

         for (BlockPos var6 : var1) {
            double var7 = var6.getX() - this.mc.player.getBlockX();
            double var9 = var6.getZ() - this.mc.player.getBlockZ();
            double var11 = var7 * var7 + var9 * var9;
            if (var11 < var3) {
               var3 = var11;
               var2 = var6;
            }
         }

         return var2;
      } catch (Exception var13) {
         return null;
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         if (this.spawnerSideColor.get().a > 5 || this.spawnerLineColor.get().a > 5 || this.rangeSideColor.get().a > 5 || this.rangeLineColor.get().a > 5) {
            this.renderSet(
               event,
               this.detectedSpawners,
               16,
               true,
               this.spawnerSideColor.get(),
               this.spawnerLineColor.get(),
               this.rangeSideColor.get(),
               this.rangeLineColor.get()
            );
            this.renderSet(
               event,
               this.trialSpawners,
               14,
               this.trialSpawnerDetection.get(),
               this.trialSideColor.get(),
               this.trialLineColor.get(),
               this.trialRangeSideColor.get(),
               this.trialRangeLineColor.get()
            );
         }
      }
   }

   private void renderSet(
      Render3DEvent event,
      Set<BlockPos> positions,
      int range,
      boolean renderRangeBox,
      SettingColor sideColor,
      SettingColor lineColor,
      SettingColor rangeSideColor,
      SettingColor rangeLineColor
   ) {
      synchronized (positions) {
         for (BlockPos var11 : positions) {
            if (this.isInRenderRange(var11)) {
               boolean var12 = this.renderRange.get() && renderRangeBox && (!this.reduceRenderSpam.get() || !this.noStorageSpawners.contains(var11));
               if (var12) {
                  Box var13 = new Box(
                     var11.getX() - range,
                     var11.getY() - range,
                     var11.getZ() - range,
                     var11.getX() + range + 1,
                     var11.getY() + range + 1,
                     var11.getZ() + range + 1
                  );
                  event.renderer
                     .box(
                        var13.minX,
                        var13.minY,
                        var13.minZ,
                        var13.maxX,
                        var13.maxY,
                        var13.maxZ,
                        rangeSideColor,
                        rangeLineColor,
                        this.shapeMode.get(),
                        0
                     );
               }

               boolean var18 = this.disabledSpawners.contains(var11);
               Color var14 = var18 ? this.disabledSideColor.get() : sideColor;
               Color var15 = var18 ? this.disabledLineColor.get() : lineColor;
               this.renderBox(event, new Box(var11), var14, var15);
            }
         }
      }

      if (this.nearestOnly.get() && this.nearestSpawner != null) {
         this.renderNearest(event, sideColor, lineColor);
      }
   }

   private void renderBox(Render3DEvent event, Box box, Color sideColor, Color lineColor) {
      if (this.traceLines.get() && !this.nearestOnly.get()) {
         this.renderLine(event, box, lineColor);
      }

      event.renderer
         .box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, sideColor, TRANSPARENT, this.shapeMode.get(), 0);
   }

   private void renderNearest(Render3DEvent event, Color sideColor, Color lineColor) {
      Box var4 = new Box(
         this.nearestSpawner.getX(),
         this.nearestSpawner.getY(),
         this.nearestSpawner.getZ(),
         this.nearestSpawner.getX(),
         this.nearestSpawner.getY(),
         this.nearestSpawner.getZ()
      );
      if (this.traceLines.get()) {
         this.renderLine(event, var4, lineColor);
      }

      event.renderer
         .box(var4.minX, var4.minY, var4.minZ, var4.maxX, var4.maxY, var4.maxZ, sideColor, TRANSPARENT, ShapeMode.Sides, 0);
   }

   private void renderLine(Render3DEvent event, Box box, Color color) {
      event.renderer
         .line(
            RenderUtils.center.x,
            RenderUtils.center.y,
            RenderUtils.center.z,
            box.minX + 0.5,
            (box.minY + box.maxY) / 2.0,
            box.minZ + 0.5,
            color
         );
   }

   private void cleanUp(Set<WorldChunk> chunks) {
      this.airDisturbanceSet.removeIf(var2 -> this.isOutOfChunks(var2, chunks));
      this.detectedSpawners.removeIf(var2 -> this.isOutOfChunks(var2, chunks));
      this.disabledSpawners.removeIf(var2 -> this.isOutOfChunks(var2, chunks));
      this.trialSpawners.removeIf(var2 -> this.isOutOfChunks(var2, chunks));
      this.noStorageSpawners.removeIf(var2 -> this.isOutOfChunks(var2, chunks));
   }

   private boolean isOutOfChunks(BlockPos pos, Set<WorldChunk> chunks) {
      assert this.mc.world != null;
      return !chunks.contains(this.mc.world.getChunk(pos));
   }

   private boolean isInRenderRange(BlockPos pos) {
      BlockPos var2 = new BlockPos(this.mc.player.getBlockX(), pos.getY(), this.mc.player.getBlockZ());
      return var2.isWithinDistance(pos, this.renderDistance.get() * 16);
   }

   @Override
   public WWidget getWidget(GuiTheme theme) {
      this.recordedPositions.sort(Comparator.comparingInt(var0 -> var0.y));
      WVerticalList var2 = theme.verticalList();
      WButton var3 = var2.add(theme.button("清除已记录的坐标")).widget();
      WTable var4 = new WTable();
      if (!this.recordedPositions.isEmpty()) {
         var2.add(var4);
      }

      var3.action = () -> {
         this.recordedPositions.clear();
         this.recordedPositionSet.clear();
         var4.clear();
         this.saveJson();
         this.saveCsv();
      };
      this.buildTable(theme, var4);
      return var2;
   }

   private void buildTable(GuiTheme theme, WTable table) {
      List var3 = new ArrayList();

      for (BlockPosBo var5 : this.recordedPositions) {
         if (!var3.contains(var5)) {
            var3.add(var5);
            table.add(theme.label("坐标: " + var5.x + ", " + var5.y + ", " + var5.z));
            WButton var6 = table.add(theme.button("前往")).widget();
            var6.action = () -> PathManagers.get().moveTo(new BlockPos(var5.x, var5.y, var5.z), true);
            WMinus var7 = table.add(theme.minus()).widget();
            var7.action = () -> {
               this.recordedPositions.remove(var5);
               this.recordedPositionSet.remove(new BlockPos(var5.x, var5.y, var5.z));
               table.clear();
               this.buildTable(theme, table);
               this.saveJson();
               this.saveCsv();
            };
            table.row();
         }
      }
   }

   private void loadRecords() {
      Path var1 = this.getRecordFolder().resolve("spawners.json");
      boolean var2 = false;
      if (Files.exists(var1)) {
         try (BufferedReader var3 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
            List<BlockPosBo> var4 = GsonUtils.GSON.fromJson(var3, (new TypeToken<List<BlockPosBo>>() {}).getType());
            if (var4 != null) {
               this.recordedPositions.addAll(var4);

               for (BlockPosBo var6 : var4) {
                  this.recordedPositionSet.add(new BlockPos(var6.x, var6.y, var6.z));
               }

               var2 = true;
            }
         } catch (Exception var12) {
         }
      }

      if (!var2) {
         var1 = this.getRecordFolder().resolve("spawners.csv");
         if (Files.exists(var1)) {
            try (BufferedReader var14 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
               var14.readLine();

               String var15;
               while ((var15 = var14.readLine()) != null) {
                  String[] var16 = var15.split(",");
                  BlockPosBo var17 = new BlockPosBo(Integer.parseInt(var16[0]), Integer.parseInt(var16[1]), Integer.parseInt(var16[2]));
                  this.recordedPositions.add(var17);
                  this.recordedPositionSet.add(new BlockPos(var17.x, var17.y, var17.z));
               }
            } catch (Exception var10) {
            }
         }
      }
   }

   private void recordPosition(BlockPos pos) {
      if (!this.recordedPositionSet.contains(pos)) {
         this.recordedPositionSet.add(pos);
         this.recordedPositions.add(new BlockPosBo(pos.getX(), pos.getY(), pos.getZ()));
         this.saveJson();
         this.saveCsv();
      }
   }

   private void saveCsv() {
      try {
         Path var1 = this.getRecordFolder().resolve("spawners.csv");
         Files.createDirectories(var1.getParent());

         try (Writer var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            var2.write("X,Y,Z\n");

            for (BlockPosBo var4 : this.recordedPositions) {
               var4.write(var2);
            }
         }
      } catch (Exception var7) {
      }
   }

   private void saveJson() {
      try {
         Path var1 = this.getRecordFolder().resolve("spawners.json");
         Files.createDirectories(var1.getParent());

         try (Writer var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GsonUtils.GSON.toJson(this.recordedPositions, var2);
         }
      } catch (Exception var7) {
      }
   }

   private Path getRecordFolder() {
      return Const.LOTUS_DIR.resolve("spawner").resolve(sanitize(LotusUtils.getServerId())).resolve(sanitize(LotusUtils.getWorldId()));
   }

   private static String sanitize(String value) {
      return value.replaceAll("[\\\\/:*?\"<>|]", "_");
   }

   @Override
   public void onDeactivate() {
      this.clearAll();
   }

   @EventHandler
   private void onScreenOpen(OpenScreenEvent event) {
      if (event.screen instanceof DisconnectedScreen || event.screen instanceof LevelLoadingScreen) {
         this.clearAll();
      }
   }

   @EventHandler
   private void onGameLeft(GameLeftEvent event) {
      this.clearAll();
   }

   private void clearAll() {
      this.airDisturbanceSet.clear();
      this.detectedSpawners.clear();
      this.disabledSpawners.clear();
      this.noStorageSpawners.clear();
      this.trialSpawners.clear();
      this.nearestSpawner = null;
   }

   static {
      for (SpawnerType var3 : SpawnerType.values()) {
         for (EntityType var5 : var3.getEntityTypes()) {
            ENTITY_TYPE_MAP.put(var5, var3);
         }
      }
   }
}
