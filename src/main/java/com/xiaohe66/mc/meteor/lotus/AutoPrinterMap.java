package com.xiaohe66.mc.meteor.lotus;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.data.SchematicHolder;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapState;
import net.minecraft.network.packet.c2s.play.RenameItemC2SPacket;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.CartographyTableScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

public class AutoPrinterMap extends WalkModule {
   public final Setting<Integer> extraRestockAmount = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("额外补货量")).description("补货时, 至少多补的数量")).min(0).sliderMax(64).defaultValue(32)).build());
   private final Setting<Boolean> autoRename = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("自动命名"))
                  .description("自动将成品地图画按投影名称命名"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> pauseTicks = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("暂停时间(tick)")).description("画完一张后的暂停时间")).min(0).sliderMax(2000).defaultValue(200)).build());
   private final Setting<String> schematicRelativePath = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                        .name("投影路径(相对)"))
                     .description("投影文件相对schematics文件夹的路径, 修改后会自动获取目录下的投影"))
                  .defaultValue("lotus/map"))
               .onChanged(this::b))
            .build()
      );
   private final Setting<String> schematicNames = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                  .name("投影名称"))
               .description("需要打印投影的文件名称, 不要带扩展名, 多个使用英文逗号分开"))
            .build()
      );
   final Setting<Boolean> renderMapRegion = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("渲染地图画区块"))
                  .description("在玩家所在高度渲染当前地图画区块(128x128)的边框, 不受模块开关限制, 初始化失败时会自动开启"))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> initialize = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("初始化"))
                     .description("使用前需要先初始化"))
                  .defaultValue(false))
               .onChanged(this::a))
            .build()
      );
   private static final SchematicPlacementManager schematicPlacementManager = DataManager.getSchematicPlacementManager();
   private static final int MAP_SIZE = 128;
   private static final int SCAN_RADIUS = 2;
   static final Color REGION_OUTLINE_COLOR = Color.ORANGE;
   static final Color REGION_FILL_COLOR = new Color(255, 170, 0, 45);
   private BlockPos mapOrigin;
   private BlockPos mapCenter;
   private BlockPos supplyChestPos;
   private BlockPos outputChestPos;
   private BlockPos cartographyTablePos;
   private BlockPos anvilPos;
   private String currentMapName;
   private final Map<Item, List<BlockPos>> carpetSupplyPositions = new HashMap<>();
   private final List<List<BlockPos>> printRows = new LinkedList<>();
   private final Map<Item, Integer> requiredCarpetCounts = new HashMap<>();
   private final Map<Item, Integer> missingCarpetCounts = new HashMap<>();
   private Item restockItem;
   private int remainingRestockAmount;
   private BlockPos restockChestPos;
   private final List<BlockPos> incorrectCarpetPositions = new ArrayList<>();
   private BlockPos breakingCarpetPos;
   private boolean inventorySorting;
   private WorldSchematic schematicWorld;
   private int currentRowIndex;
   private int currentWaypointIndex;
   private BlockPos currentWaypoint;
   private final AutoPrinterMapRenderListener renderListener = new AutoPrinterMapRenderListener(this);

   public AutoPrinterMap() {
      super("M制图师", "自动打印地图画(仅地毯), 需要搭配<Lotus-制图平台>使用, 投影原点必须是左上角。补给箱需提供空地图、玻璃板、铁砧和经验瓶。由<1n8>友情协助开发。");
      MeteorClient.EVENT_BUS.subscribe(this.renderListener);
      this.a(Steps.LOAD_SCHEMATIC, this::M);
      this.a(Steps.CHECK_BACKPACK, this::J);
      this.a(Steps.TAKE_ITEM, this::I);
      this.a(Steps.READY, this::w);
      this.a(Steps.NEXT, this::x);
      this.a(Steps.BREAK, this::H);
      this.a(Steps.OPEN_PRINTER, this::P);
      this.a(Steps.SUPPLY, this::G);
      this.a(Steps.DRAW, this::F);
      this.a(Steps.USE, this::E);
      this.a(Steps.LOCK, this::D);
      this.a(Steps.PUT, this::C);
      this.a(Steps.SORT, this::O);
   }

   @Override
   protected boolean a() {
      return true;
   }

   @Override
   protected boolean b() {
      return this.currentStep != Steps.WALKING && this.currentStep != Steps.NEXT;
   }

   @Override
   public void onActivate() {
      if (this.printRows.isEmpty()) {
         this.warning("启动前没有初始化, 自动初始化", new Object[0]);
         this.a(true);
         if (this.printRows.isEmpty()) {
            this.warning("自动初始化失败", new Object[0]);
            this.toggle();
            return;
         }
      }

      super.onActivate();
      LotusUtils.f();
      this.warning("延迟启动...", new Object[0]);
      this.d(Steps.LOAD_SCHEMATIC);
   }

   private void w() {
      this.T();
      this.currentRowIndex = 0;
      this.currentWaypointIndex = 0;
      this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
      this.Q();
      this.K();
   }

   private void x() {
      while (true) {
         List rowWaypoints = this.printRows.get(this.currentRowIndex);
         this.currentWaypoint = (BlockPos)rowWaypoints.get(this.currentWaypointIndex);
         List<BlockPos> nearbyPositions = this.a(this.currentWaypoint);
         ArrayList<BlockPos> positions = new ArrayList<>(nearbyPositions.size());

         for (BlockPos targetPos : nearbyPositions) {
            BlockState expectedState = this.schematicWorld.getBlockState(targetPos);
            if (!expectedState.isAir()) {
               BlockState actualState = this.mc.world.getBlockState(targetPos);
               Item expectedItem = expectedState.getBlock().asItem();
               if (expectedItem != actualState.getBlock().asItem()) {
                  if (!actualState.isAir() && actualState.getBlock() != Blocks.WATER) {
                     this.incorrectCarpetPositions.add(targetPos);
                  } else {
                     positions.add(targetPos);
                  }
               }
            }
         }

         if (!this.incorrectCarpetPositions.isEmpty()) {
            LotusUtils.i();
            this.currentStep = Steps.BREAK;
            return;
         }

         if (positions.isEmpty()) {
            this.currentWaypointIndex++;
            if (this.currentWaypointIndex < rowWaypoints.size()) {
               continue;
            }

            this.K();
            return;
         }

         Box playerBounds = this.mc.player.getBoundingBox();
         if (!playerBounds.intersects(new Box(this.currentWaypoint))) {
            this.a(this.currentWaypoint, 0, Steps.NEXT);
            return;
         }

         boolean condition = true;
         BlockPos blockPos = null;

         for (BlockPos targetPos2 : positions) {
            BlockState expectedState2 = this.schematicWorld.getBlockState(targetPos2);
            Item item = expectedState2.getBlock().asItem();
            ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == item);
            if (stack.isEmpty()) {
               this.info("缺少物品, 重新检查物品量", new Object[0]);
               this.K();
               return;
            }

            if (!playerBounds.intersects(new Box(targetPos2))) {
               condition = false;
               if (this.currentRowIndex % 2 == 0) {
                  if (targetPos2.getX() < this.currentWaypoint.getX() - 2) {
                     blockPos = targetPos2;
                  }
               } else if (targetPos2.getX() > this.currentWaypoint.getX() + 2) {
                  blockPos = targetPos2;
               }
            }
         }

         BlockPos neighborPos;
         label103: {
            if (!condition) {
               if (blockPos != null) {
                  this.info("检测到前面出现错误, 回去修复", new Object[0]);
                  this.currentWaypointIndex--;
               }
            } else {
               this.info("可能挡住脚下了, 尝试移动", new Object[0]);
               int[] horizontalOffsets = this.currentRowIndex % 2 == 0 ? new int[]{-1, -2, 1, 2} : new int[]{1, 1, -2};

               for (int horizontalOffset : horizontalOffsets) {
                  neighborPos = this.currentWaypoint.add(horizontalOffset, 0, 0);
                  BlockState neighborSchematicState = this.schematicWorld.getBlockState(neighborPos);
                  if (neighborSchematicState.isAir()) {
                     break label103;
                  }

                  BlockState blockState = this.mc.world.getBlockState(neighborPos);
                  if (HeItemUtils.b(blockState.getBlock().asItem())) {
                     break label103;
                  }
               }

               this.warning("找不到可以移动的位置...", new Object[0]);
            }

            return;
         }

         this.a(neighborPos, 0, Steps.NEXT);
         return;
      }
   }

   private void C() {
      ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.FILLED_MAP);
      if (stack.isEmpty()) {
         this.y();
         this.N();
         this.currentStep = Steps.LOAD_SCHEMATIC;
         this.info("暂停一会, 等待水收回...", new Object[0]);
         this.c((Integer)this.pauseTicks.get());
      } else {
         MapState mapState = FilledMapItem.getMapState(stack, this.mc.world);
         if (!mapState.locked) {
            this.currentStep = Steps.LOCK;
         } else {
            if ((Boolean)this.autoRename.get()) {
               Text text = stack.getCustomName();
               if (text == null || !this.currentMapName.equals(text.getString())) {
                  this.currentStep = Steps.USE;
                  return;
               }
            }

            BlockPos blockPos = this.d(this.outputChestPos);
            if (this.a(blockPos, 1.0)) {
               this.info("前往放入成品", new Object[0]);
               this.a(blockPos, 0, Steps.PUT);
            } else {
               this.a(this.outputChestPos, value2 -> {
                  this.info("放入成品地图", new Object[0]);
                  InvUtils.shiftClick().slot(this.t());
                  this.l();
               });
            }
         }
      }
   }

   private void D() {
      if (this.mc.world.getBlockState(this.cartographyTablePos).getBlock() != Blocks.CARTOGRAPHY_TABLE) {
         this.warning("制图台位置错误, 稍后重启", new Object[0]);
         this.e(Steps.LOCK);
      } else {
         BlockPos blockPos = this.d(this.cartographyTablePos);
         if (this.a(blockPos, 1.0)) {
            this.info("前往制图台", new Object[0]);
            this.a(blockPos, 0, Steps.LOCK);
         } else {
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               if (blockPos != this.cartographyTablePos) {
                  HeBlockUtils.b(this.cartographyTablePos, Direction.UP);
               } else {
                  HeBlockUtils.c(this.cartographyTablePos);
               }

               this.l();
            } else if (this.mc.player.currentScreenHandler instanceof CartographyTableScreenHandler cartographyTableScreenHandler) {
               if (cartographyTableScreenHandler.getSlot(0).getStack().isEmpty()) {
                  ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.FILLED_MAP);
                  if (stack.isEmpty()) {
                     this.warning("身上没有已绘制的地图, 重新绘制", new Object[0]);
                     this.a(Steps.SUPPLY);
                     return;
                  }

                  MapState mapState = FilledMapItem.getMapState(stack, this.mc.world);
                  if (mapState.locked) {
                     this.info("已锁定, 不需要锁定", new Object[0]);
                     this.a(Steps.USE);
                     return;
                  }

                  InvUtils.shiftClick().slot(this.t());
               } else if (cartographyTableScreenHandler.getSlot(1).getStack().isEmpty()) {
                  ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == Items.GLASS_PANE);
                  if (stack2.isEmpty()) {
                     this.warning("身上没有玻璃板, 去补给", new Object[0]);
                     this.a(Steps.SUPPLY);
                     return;
                  }

                  InvUtils.shiftClick().slot(this.t());
               } else if (!cartographyTableScreenHandler.getSlot(2).getStack().isEmpty()) {
                  this.info("锁定地图", new Object[0]);
                  InvUtils.shiftClick().slotId(2);
                  this.a(this.autoRename.get() ? Steps.USE : Steps.PUT);
               }

               this.l();
            }
         }
      }
   }

   private void E() {
      if (!(Boolean)this.autoRename.get()) {
         this.C();
      } else if (this.mc.player.currentScreenHandler instanceof AnvilScreenHandler anvilScreenHandler) {
         if (anvilScreenHandler.getSlot(0).getStack().isEmpty()) {
            ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) this::a);
            if (stack.isEmpty()) {
               this.a(Steps.PUT);
               return;
            }

            InvUtils.shiftClick().slot(this.t());
         } else {
            ItemStack stack2 = anvilScreenHandler.getSlot(2).getStack();
            Text text = stack2.getCustomName();
            if (text != null && this.currentMapName.equals(text.getString())) {
               this.info("命名完成: %s", new Object[]{this.currentMapName});
               InvUtils.shiftClick().slotId(2);
               this.a(Steps.PUT);
               return;
            }

            this.info("命名地图: %s", new Object[]{this.currentMapName});
            anvilScreenHandler.setNewItemName(this.currentMapName);
            TextFieldWidget textFieldWidget = ((AnvilScreen)this.mc.currentScreen).nameField;
            textFieldWidget.setText(this.currentMapName);
            textFieldWidget.setCursorToEnd(false);
            this.mc.player.networkHandler.sendPacket(new RenameItemC2SPacket(this.currentMapName));
         }

         this.l();
      } else if (this.mc.player.experienceLevel < 1) {
         ItemStack stack3 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.EXPERIENCE_BOTTLE);
         if (stack3.isEmpty()) {
            this.info("缺少XP, 前往补给", new Object[0]);
            this.currentStep = Steps.SUPPLY;
         } else {
            HeInvUtils.a(this.t());
            Rotations.rotate(this.mc.player.getYaw(), 90.0, () -> this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND));
            this.c(20);
         }
      } else {
         BlockPos blockPos = this.d(this.anvilPos);
         if (this.a(blockPos, 1.0)) {
            this.info("前往铁砧", new Object[0]);
            this.a(blockPos, 0, Steps.USE);
         } else if (!(this.mc.world.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock)) {
            ItemStack stack4 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == Items.ANVIL);
            if (stack4.isEmpty()) {
               this.info("铁砧损坏且背包没有铁砧, 前往补给", new Object[0]);
               this.currentStep = Steps.SUPPLY;
            } else {
               this.info("补放铁砧", new Object[0]);
               HeInvUtils.a(this.t());
               HeBlockUtils.d(this.anvilPos);
               this.l();
            }
         } else {
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               if (blockPos != this.anvilPos) {
                  HeBlockUtils.b(this.anvilPos, Direction.UP);
               } else {
                  HeBlockUtils.c(this.anvilPos);
               }

               this.l();
            }
         }
      }
   }

   private boolean a(ItemStack stack) {
      if (stack.getItem() != Items.FILLED_MAP) {
         return false;
      } else {
         Text text = stack.getCustomName();
         return text == null || !this.currentMapName.equals(text.getString());
      }
   }

   private void F() {
      ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.FILLED_MAP);
      if (!stack.isEmpty()) {
         this.warning("地图绘制完成", new Object[0]);
         this.currentStep = Steps.LOCK;
      } else if (!(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         this.a(Steps.DRAW);
      } else {
         ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == Items.MAP);
         if (stack2.isEmpty()) {
            this.currentStep = Steps.SUPPLY;
         } else if (this.a(this.mapCenter, 2.0)) {
            this.warning("前往地图中心", new Object[0]);
            this.a(this.mapCenter, 1, Steps.DRAW);
         } else {
            int number = this.t();
            if (number != this.mc.player.getInventory().getSelectedSlot()) {
               HeInvUtils.a(number);
               this.l();
            } else {
               this.warning("绘制地图, 并等待加载...", new Object[0]);
               this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
               this.c((Integer)this.pauseTicks.get());
            }
         }
      }
   }

   private void G() {
      PlayerInventory inventory = this.mc.player.getInventory();
      boolean condition = false;
      boolean condition2 = false;
      boolean condition3 = false;
      boolean condition4 = false;

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         Item item = inventory.getStack(slotIndex).getItem();
         if (item == Items.GLASS_PANE) {
            condition2 = true;
         } else if (item == Items.MAP) {
            condition = true;
         } else if (item == Items.ANVIL) {
            condition3 = true;
         } else if (item == Items.EXPERIENCE_BOTTLE) {
            condition4 = true;
         }
      }

      boolean condition5 = !condition3 && !(this.mc.world.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock);
      boolean condition6 = !condition4 && this.mc.player.experienceLevel < 1;
      if (condition && condition2 && !condition5 && !condition6) {
         this.a(Steps.DRAW);
      } else {
         BlockPos blockPos = this.d(this.supplyChestPos);
         if (this.a(blockPos, 1.0)) {
            this.info("前往补给", new Object[0]);
            this.a(blockPos, 0, Steps.SUPPLY);
         } else {
            boolean condition7 = !condition;
            boolean condition8 = !condition2;
            Direction direction = blockPos != this.supplyChestPos ? Direction.UP : null;
            this.a(
               this.supplyChestPos,
               direction,
               value -> {
                  ItemStack stack = this.d(
                     value2 -> {
                        Item item2 = value2.getItem();
                        return condition7 && item2 == Items.MAP
                           || condition8 && item2 == Items.GLASS_PANE
                           || condition5 && item2 == Items.ANVIL
                           || condition6 && item2 == Items.EXPERIENCE_BOTTLE;
                     }
                  );
                  if (stack.isEmpty()) {
                     ArrayList items = new ArrayList();
                     if (condition7) {
                        items.add(Names.get(Items.MAP));
                     }

                     if (condition8) {
                        items.add(Names.get(Items.GLASS_PANE));
                     }

                     if (condition5) {
                        items.add(Names.get(Items.ANVIL));
                     }

                     if (condition6) {
                        items.add(Names.get(Items.EXPERIENCE_BOTTLE));
                     }

                     this.warning("无法补给, 缺少物品: %s, 稍后重启", new Object[]{String.join(", ", items)});
                     this.e(Steps.SUPPLY);
                  } else {
                     int slotIndex2 = this.p();
                     if (slotIndex2 != -1) {
                        this.info("补给: %s", new Object[]{Names.get(stack)});
                        if (stack.getItem() == Items.EXPERIENCE_BOTTLE) {
                           InvUtils.shiftClick().slotId(this.v());
                        } else {
                           int number = SlotUtils.indexToId(slotIndex2);
                           HeInvUtils.d(this.v(), number);
                        }

                        this.l();
                     } else {
                        ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value3 -> HeItemUtils.b(value3.getItem()));
                        if (!stack2.isEmpty()) {
                           this.info("背包没有空位, 丢弃地毯: %s", new Object[]{Names.get(stack2)});
                           InvUtils.drop().slot(this.t());
                           this.l();
                           return;
                        }

                        this.warning("身上没有空位, 且没有可丢弃的地毯, 稍后重启", new Object[0]);
                        this.e(Steps.SUPPLY);
                     }
                  }
               }
            );
         }
      }
   }

   private void H() {
      while (true) {
         if (this.breakingCarpetPos == null) {
            if (this.incorrectCarpetPositions.isEmpty()) {
               this.currentStep = Steps.OPEN_PRINTER;
               return;
            }

            this.breakingCarpetPos = this.incorrectCarpetPositions.removeFirst();
         }

         BlockState blockState = this.schematicWorld.getBlockState(this.breakingCarpetPos);
         BlockState blockState2 = this.mc.world.getBlockState(this.breakingCarpetPos);
         Item item = blockState.getBlock().asItem();
         if (item != blockState2.getBlock().asItem() && !blockState2.isAir()) {
            if (this.b(this.breakingCarpetPos, 4.1)) {
               BlockPos z2 = new BlockPos(this.breakingCarpetPos.getX(), this.currentWaypoint.getY(), this.currentWaypoint.getZ());
               this.a(z2, 1, Steps.BREAK);
               return;
            }

            LotusUtils.i();
            HeRotationUtils.a(this.breakingCarpetPos, (Runnable)(() -> BlockUtils.breakBlock(this.breakingCarpetPos, true)));
            return;
         }

         this.breakingCarpetPos = null;
      }
   }

   private void I() {
      if (this.restockItem == null) {
         if (this.missingCarpetCounts.isEmpty()) {
            this.J();
            return;
         }

         List items = this.printRows.get(this.currentRowIndex);
         int number = Math.clamp((long)this.currentWaypointIndex, 0, items.size() - 1);
         Vec3d position = ((BlockPos)items.get(number)).toCenterPos();
         Vec3d position2 = this.mc.player.getEntityPos();
         double decimalValue = Double.MAX_VALUE;
         BlockPos blockPos = null;
         Item item = null;

         for (Item item2 : this.missingCarpetCounts.keySet()) {
            for (BlockPos blockPos2 : this.carpetSupplyPositions.get(item2)) {
               Vec3d position3 = blockPos2.toCenterPos();
               double distance = position.distanceTo(position3);
               double distance2 = position2.distanceTo(position3);
               double decimalValue2 = Math.min(distance, distance2);
               if (decimalValue2 < decimalValue) {
                  decimalValue = decimalValue2;
                  blockPos = blockPos2;
                  item = item2;
               }
            }
         }

         if (blockPos == null) {
            String text = this.missingCarpetCounts.keySet().stream().<CharSequence>map(Names::get).collect(Collectors.joining(","));
            this.a("无法补货, 缺少补给点: " + text);
            return;
         }

         this.restockChestPos = blockPos;
         this.restockItem = item;
         this.remainingRestockAmount = this.missingCarpetCounts.remove(item) + (Integer)this.extraRestockAmount.get();
      }

      if (this.a(this.restockChestPos, 3.0)) {
         this.info("前往补货: %s = %s", new Object[]{Names.get(this.restockItem), this.remainingRestockAmount});
         this.a(this.restockChestPos, 2, Steps.TAKE_ITEM);
      } else {
         ItemClearUp itemClearUp = (ItemClearUp)Modules.get().get(ItemClearUp.class);
         if (!itemClearUp.b() && itemClearUp.m() <= 0) {
            this.a(this.restockChestPos, value -> {
               if (this.r()) {
                  this.info("背包满了, 尝试清理", new Object[0]);
                  Map lookup = this.L();
                  Item item3 = this.a(lookup);
                  if (item3 != Items.AIR) {
                     ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == item3);
                     if (!stack.isEmpty()) {
                        this.info("丢弃无用地毯: %s", new Object[]{Names.get(item3)});
                        InvUtils.drop().slot(this.t());
                        this.l();
                        return;
                     }
                  }

                  this.warning("无法清理背包, 尝试整理", new Object[0]);
                  this.b(Steps.SORT);
               } else {
                  ItemStack stack2 = this.d(value3 -> value3.getItem() == this.restockItem);
                  if (stack2.isEmpty()) {
                     this.warning("无法补货: %s, 稍后重启", new Object[]{Names.get(this.restockItem)});
                     this.e(Steps.CHECK_BACKPACK);
                  } else {
                     int count = stack2.getCount();
                     InvUtils.shiftClick().slotId(this.v());
                     if (this.remainingRestockAmount <= count) {
                        this.restockItem = null;
                        this.a(Steps.TAKE_ITEM);
                     } else {
                        this.remainingRestockAmount -= count;
                     }

                     this.l();
                  }
               }
            });
         }
      }
   }

   private Item a(Map<Item, Integer> numberByItem) {
      for (Entry entry : numberByItem.entrySet()) {
         Item key = (Item)entry.getKey();
         if (!this.requiredCarpetCounts.containsKey(key)) {
            return key;
         }

         if ((Integer)entry.getValue() > this.requiredCarpetCounts.get(key) + 64) {
            return key;
         }
      }

      return Items.AIR;
   }

   private void J() {
      Map lookup = this.L();
      this.missingCarpetCounts.clear();

      for (Entry entry : this.requiredCarpetCounts.entrySet()) {
         Item key = (Item)entry.getKey();
         int number = (Integer)entry.getValue();
         Integer number2 = (Integer)lookup.get(key);
         if (number2 == null) {
            this.missingCarpetCounts.put(key, number);
         } else if (number2 < number) {
            this.missingCarpetCounts.put(key, number - number2);
         }
      }

      if (this.missingCarpetCounts.isEmpty()) {
         this.Q();
         this.currentStep = Steps.NEXT;
      } else {
         LotusUtils.i();
         this.restockItem = null;
         this.currentStep = Steps.TAKE_ITEM;
      }
   }

   private void K() {
      byte byteValue = 5;
      int number = this.currentRowIndex;

      while (this.currentRowIndex < this.printRows.size()) {
         this.requiredCarpetCounts.clear();
         int number2 = byteValue * this.currentRowIndex;
         int number3 = number2 + byteValue - 1;
         number3 = Math.min(number3, 127);
         number2 = Math.clamp((long)number2, 0, number3 - 2);

         for (int index = number2; index <= number3; index++) {
            for (int index2 = 0; index2 < 128; index2++) {
               BlockPos blockPos = this.mapOrigin.add(index2, 0, index);
               BlockState blockState = this.schematicWorld.getBlockState(blockPos);
               if (!blockState.isAir()) {
                  BlockState blockState2 = this.mc.world.getBlockState(blockPos);
                  Item item = blockState.getBlock().asItem();
                  if (item != blockState2.getBlock().asItem()) {
                     if (blockState2.getBlock() == Blocks.VOID_AIR) {
                        this.warning("区块未加载, 稍后重启", new Object[0]);
                        this.e(Steps.NEXT);
                        return;
                     }

                     this.requiredCarpetCounts.merge(item, 1, Integer::sum);
                  }
               }
            }
         }

         if (!this.requiredCarpetCounts.isEmpty()) {
            this.info("开始打印第[%s]行, 共[%s]行", new Object[]{this.currentRowIndex + 1, this.printRows.size()});
            this.currentWaypointIndex = 0;
            this.J();
            return;
         }

         this.currentRowIndex++;
         if (this.currentRowIndex >= this.printRows.size()) {
            if (number == 0) {
               this.S();
            } else {
               this.currentRowIndex = 0;
               this.currentWaypointIndex = 0;
            }

            return;
         }
      }

      this.S();
   }

   private Map<Item, Integer> L() {
      PlayerInventory inventory = this.mc.player.getInventory();
      HashMap<Item, Integer> numberByItem = new HashMap<>();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         ItemStack stack = inventory.getStack(slotIndex);
         Item item = stack.getItem();
         if (HeItemUtils.b(item)) {
            numberByItem.merge(item, stack.getCount(), Integer::sum);
         }
      }

      return numberByItem;
   }

   private void M() {
      String text = (String)this.schematicNames.get();
      if (StringUtils.isBlank(text)) {
         this.warning("所有投影都打印完毕, 结束", new Object[0]);
         this.toggle();
      } else {
         String[] texts = text.split(",");
         SchematicPlacement schematicPlacement = schematicPlacementManager.getSelectedSchematicPlacement();
         if (schematicPlacement != null && schematicPlacement.isEnabled()) {
            Path path = schematicPlacement.getSchematicFile();
            if (path != null) {
               for (String text2 : texts) {
                  if (text2.equals(schematicPlacement.getName())) {
                     this.info("继续打印", new Object[0]);
                     this.currentMapName = text2;
                     this.w();
                     return;
                  }
               }
            }

            schematicPlacement.setEnabled(false);
         }

         String text3 = (String)this.schematicRelativePath.get() + File.separator + texts[0] + ".litematic";
         Path path2 = DataManager.getSchematicsBaseDirectory().resolve(text3);
         LitematicaSchematic litematicaSchematic = SchematicHolder.getInstance().getOrLoad(path2);
         if (litematicaSchematic == null) {
            this.warning("投影文件加载失败: %s", new Object[]{path2});
         } else {
            SchematicPlacement schematicPlacement2 = SchematicPlacement.createFor(litematicaSchematic, this.mapOrigin, texts[0], true, true);
            schematicPlacementManager.addSchematicPlacement(schematicPlacement2, false);
            schematicPlacementManager.setSelectedSchematicPlacement(schematicPlacement2);
            this.currentMapName = texts[0];
            this.warning("加载投影: %s", new Object[]{path2.getFileName()});
            this.c(Steps.READY);
         }
      }
   }

   private void N() {
      SchematicPlacement schematicPlacement = schematicPlacementManager.getSelectedSchematicPlacement();
      if (schematicPlacement != null && schematicPlacement.isEnabled()) {
         this.warning("移除投影 : %s", new Object[]{schematicPlacement.getName()});
         schematicPlacement.setEnabled(false);
         String text = Stream.of(((String)this.schematicNames.get()).split(",")).filter(text2 -> !text2.equals(schematicPlacement.getName())).collect(Collectors.joining(","));
         this.schematicNames.set(text);
         schematicPlacementManager.removeSchematicPlacement(schematicPlacement);
      }
   }

   private void a(Boolean condition) {
      if (Boolean.TRUE.equals(condition)) {
         this.initialize.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            this.T();
            BlockPos blockPos = this.mc.player.getBlockPos();
            int regionCoordinate = Math.floorDiv(blockPos.getX() + 64, 128) * 128 - 64;
            int regionCoordinate2 = Math.floorDiv(blockPos.getZ() + 64, 128) * 128 - 64;
            this.mapOrigin = new BlockPos(regionCoordinate, blockPos.getY(), regionCoordinate2);
            BlockPos blockPos2 = this.mc.player.getBlockPos();
            short shortValue = 128;
            Box bounds = new Box(blockPos2.getX() - shortValue, blockPos2.getY() - 2, blockPos2.getZ() - shortValue, blockPos2.getX() + shortValue, blockPos2.getY() + 4, blockPos2.getZ() + shortValue);
            List<ItemFrameEntity> itemFrameEntityList = this.mc.world.getEntitiesByClass(ItemFrameEntity.class, bounds, value -> !value.getHeldItemStack().isEmpty());
            this.carpetSupplyPositions.clear();

            for (ItemFrameEntity itemFrameEntity : itemFrameEntityList) {
               BlockPos attachedPos = itemFrameEntity.getAttachedBlockPos();
               if (attachedPos != null) {
                  BlockPos blockPos3 = attachedPos.offset(itemFrameEntity.getFacing().getOpposite());
                  BlockState blockState = this.mc.world.getBlockState(blockPos3);
                  Block block = blockState.getBlock();
                  if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) {
                     ItemStack heldStack = itemFrameEntity.getHeldItemStack();
                     Item item = heldStack.getItem();
                     if (item == Items.REDSTONE) {
                        this.supplyChestPos = blockPos3;
                     } else if (item == Items.REDSTONE_BLOCK) {
                        this.outputChestPos = blockPos3;
                     } else if (HeItemUtils.b(item)) {
                        List items = this.carpetSupplyPositions.computeIfAbsent(item, value2 -> new ArrayList<>());
                        items.add(blockPos3);
                     }
                  }
               }
            }

            if (this.supplyChestPos == null) {
               this.a("未识别到<补给>容器");
            } else if (this.outputChestPos == null) {
               this.a("未识别到<输出>容器");
            } else {
               this.mapCenter = this.mapOrigin.add(64, 0, 64);
               this.cartographyTablePos = this.g((Predicate<Block>)(value3 -> value3 == Blocks.CARTOGRAPHY_TABLE));
               if (this.cartographyTablePos == null) {
                  this.a("未识别到<制图台>");
                  this.warning("请检查是否对齐地图画区块: 玩家需站在该区块内, 可对照脚下的区块边框", new Object[0]);
               } else {
                  this.anvilPos = this.g((Predicate<Block>)(value4 -> value4 instanceof AnvilBlock));
                  if (this.anvilPos == null) {
                     this.a("未识别到<铁砧>");
                  } else if (this.carpetSupplyPositions.size() < HeItemUtils.items.size()) {
                     ArrayList<Item> items2 = new ArrayList<>(HeItemUtils.items);

                     for (Item item2 : this.carpetSupplyPositions.keySet()) {
                        items2.remove(item2);
                     }

                     String text = items2.stream().<CharSequence>map(Names::get).collect(Collectors.joining(","));
                     this.a("缺少地毯容器: %s", text);
                  } else {
                     this.printRows.clear();
                     byte byteValue = 2;
                     byte byteValue2 = 5;
                     byte byteValue3 = 2;
                     byte byteValue4 = 126;
                     int count = 2;

                     while (true) {
                        ArrayList items3 = new ArrayList();

                        for (byte index = byteValue3; index <= byteValue4; index += byteValue) {
                           items3.add(this.mapOrigin.add(index, 0, count));
                        }

                        items3.add(this.mapOrigin.add(127, 0, count));
                        this.printRows.add(items3);
                        count += byteValue2;
                        if (count >= 128) {
                           if (count < 130) {
                              ArrayList items4 = new ArrayList();

                              for (byte index2 = byteValue4; index2 >= 0; index2 -= byteValue) {
                                 items4.add(this.mapOrigin.add(index2, 0, byteValue4));
                              }

                              items4.add(this.mapOrigin.add(0, 0, count));
                              this.printRows.add(items4);
                           }
                           break;
                        }

                        ArrayList items5 = new ArrayList();

                        for (byte index3 = byteValue4; index3 >= 0; index3 -= byteValue) {
                           items5.add(this.mapOrigin.add(index3, 0, count));
                        }

                        items5.add(this.mapOrigin.add(0, 0, count));
                        this.printRows.add(items5);
                        count += byteValue2;
                        if (count >= 128) {
                           if (count < 130) {
                              ArrayList items6 = new ArrayList();

                              for (byte index4 = byteValue3; index4 < 128; index4 += byteValue) {
                                 items6.add(this.mapOrigin.add(index4, 0, byteValue4));
                              }

                              items6.add(this.mapOrigin.add(127, 0, count));
                              this.printRows.add(items6);
                           }
                           break;
                        }
                     }

                     int number = this.carpetSupplyPositions.values().stream().mapToInt(List::size).sum();
                     this.warning("初始化成功, 共[%s]个补给点, 共需打印[%s]行", new Object[]{number, this.printRows.size() + 1});
                     if ((Boolean)this.renderMapRegion.get()) {
                        this.renderMapRegion.set(false);
                        this.warning("已自动关闭<渲染地图画区块>", new Object[0]);
                     }
                  }
               }
            }
         } else {
            this.a("玩家或世界未加载");
         }
      }
   }

   private void a(String text, Object... values) {
      this.warning(text, values);
      if (!(Boolean)this.renderMapRegion.get()) {
         this.renderMapRegion.set(true);
         this.warning("已自动开启<渲染地图画区块>", new Object[0]);
      }
   }

   private BlockPos g(Predicate<Block> predicate) {
      byte byteValue = 8;

      for (int index = -2; index <= 1; index++) {
         for (int index2 = -byteValue; index2 < byteValue; index2++) {
            for (int index3 = -byteValue; index3 < byteValue; index3++) {
               BlockPos blockPos = this.mapCenter.add(index2, index, index3);
               Block block = this.mc.world.getBlockState(blockPos).getBlock();
               if (predicate.test(block)) {
                  return blockPos;
               }
            }
         }
      }

      return null;
   }

   private List<BlockPos> a(BlockPos blockPos) {
      byte byteValue = 5;
      ArrayList items = new ArrayList((2 + byteValue + 1) * byteValue);
      if (this.currentRowIndex % 2 == 0) {
         int number = Math.max(-2 - byteValue, this.mapOrigin.getX() - blockPos.getX());

         for (int index = number; index <= 1; index++) {
            for (int index2 = -2; index2 <= 2; index2++) {
               items.add(blockPos.add(index, 0, index2));
            }
         }
      } else {
         int number2 = Math.min(2 + byteValue, this.mapOrigin.getX() + 127 - blockPos.getX());

         for (int index3 = number2; index3 >= -1; index3--) {
            for (int index4 = -2; index4 <= 2; index4++) {
               items.add(blockPos.add(index3, 0, index4));
            }
         }
      }

      return items;
   }

   private List<BlockPos> c(BlockPos blockPos) {
      ArrayList items = new ArrayList();
      if (this.currentRowIndex % 2 == 0) {
         for (int index = -2; index <= 2; index++) {
            this.a(blockPos, 2, index, items);
         }
      } else {
         for (int index2 = 2; index2 >= -2; index2--) {
            this.a(blockPos, 2, index2, items);
         }
      }

      return items;
   }

   private void a(BlockPos blockPos, int number, int number2, List<BlockPos> positions) {
      int[] numbers = new int[number * 2 + 1];
      int index = 1;

      for (int index2 = 1; index <= number; index++) {
         numbers[index2] = -index;
         numbers[++index2] = index;
         index2++;
      }

      for (int number3 : numbers) {
         BlockPos blockPos2 = blockPos.add(number2, 0, number3);
         BlockState blockState = this.schematicWorld.getBlockState(blockPos2);
         if (!blockState.isAir()) {
            BlockState blockState2 = this.mc.world.getBlockState(blockPos2);
            Item item = blockState.getBlock().asItem();
            Block block = blockState2.getBlock();
            if (item != block.asItem() && (blockState2.isAir() || block == Blocks.WATER)) {
               positions.add(blockPos2);
            }
         }
      }
   }

   private void O() {
      ItemClearUp itemClearUp = (ItemClearUp)Modules.get().get(ItemClearUp.class);
      if (!itemClearUp.isActive()) {
         this.warning("快捷物品操作模块未开启, 跳过排序", new Object[0]);
         itemClearUp.toggle();
      } else if (!(this.mc.currentScreen instanceof InventoryScreen)) {
         this.mc.setScreen(new InventoryScreen(this.mc.player));
         this.l();
      } else if (!this.inventorySorting) {
         itemClearUp.a();
         this.inventorySorting = true;
         this.l();
      } else if (itemClearUp.b()) {
         this.l();
      } else {
         this.inventorySorting = false;
         this.mc.setScreen(null);
         this.c(Steps.TAKE_ITEM);
      }
   }

   private void P() {
      this.Q();
      this.c(Steps.NEXT);
   }

   private void Q() {
      this.R();
      LotusUtils.h();
   }

   private void R() {
      Printer printer = (Printer)Modules.get().get(Printer.class);
      printer.a(() -> {
         if (this.currentWaypoint == null) {
            return Collections.emptyList();
         } else {
            return this.mc.player.getEntityPos().distanceTo(this.currentWaypoint.toCenterPos()) > 10.0 ? Collections.emptyList() : this.c(this.currentWaypoint);
         }
      });
   }

   private void S() {
      this.info("地毯打印完毕, 开始绘制地图", new Object[0]);
      LotusUtils.i();
      this.currentStep = Steps.SUPPLY;
   }

   public WWidget getWidget(GuiTheme guiTheme) {
      WVerticalList wVerticalList = guiTheme.verticalList();
      WTable wTable = (WTable)wVerticalList.add(guiTheme.table()).expandX().widget();
      WButton wButton = (WButton)wTable.add(guiTheme.button("打开投影目录")).expandX().widget();
      wButton.action = () -> {
         Path path = DataManager.getSchematicsBaseDirectory();
         File file = path.toFile();
         LotusUtils.a(file);
      };
      WButton wButton2 = (WButton)wTable.add(guiTheme.button("打开地图画目录")).expandX().widget();
      wButton2.action = () -> {
         File file2 = this.V().toFile();
         LotusUtils.a(file2);
      };
      return wVerticalList;
   }

   private void T() {
      this.requiredCarpetCounts.clear();
      this.missingCarpetCounts.clear();
      this.incorrectCarpetPositions.clear();
      this.restockItem = null;
      this.restockChestPos = null;
      this.breakingCarpetPos = null;
      this.inventorySorting = false;
      this.currentWaypoint = null;
   }

   private void e(Step step) {
      HeInvUtils.a();
      this.B();
      this.d(step);
   }

   private void b(String text) {
      Collection<File> fileList = this.U();
      String text2 = fileList.stream().map(File::getName).map(text3 -> {
         int number = text3.indexOf(46);
         return number > 0 ? text3.substring(0, number) : text3;
      }).sorted(NumberNameComparator.INSTANCE).collect(Collectors.joining(","));
      if (!text2.isEmpty()) {
         this.info("投影文件已更新, 请重新打开界面 : %s", new Object[]{text2});
         this.schematicNames.set(text2);
      }
   }

   private Collection<File> U() {
      Path path = this.W();
      File file = path.toFile();
      return (Collection<File>)(file.exists() && file.isDirectory() ? FileUtils.listFiles(file, new String[]{".litematic"}, false) : Collections.emptyList());
   }

   private Path V() {
      Path path = this.W();

      try {
         Files.createDirectories(path);
      } catch (IOException ioException) {
         this.error("创建投影目录失败 : {}", new Object[]{ioException.getMessage()});
      }

      return path;
   }

   private Path W() {
      String text = (String)this.schematicRelativePath.get();
      return DataManager.getSchematicsBaseDirectory().resolve(text);
   }

   private BlockPos d(BlockPos blockPos) {
      int number = this.mc.player.getBlockY();
      return blockPos.getY() < number ? new BlockPos(blockPos.getX(), number, blockPos.getZ()) : blockPos;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      LotusUtils.i();
      LotusUtils.g();
      this.T();
   }

   // $VF: synthetic method
   static MinecraftClient a(AutoPrinterMap autoPrinterMap) {
      return autoPrinterMap.mc;
   }

   // $VF: synthetic method
   static MinecraftClient b(AutoPrinterMap autoPrinterMap) {
      return autoPrinterMap.mc;
   }

   // $VF: synthetic method
   static MinecraftClient c(AutoPrinterMap autoPrinterMap) {
      return autoPrinterMap.mc;
   }
}
